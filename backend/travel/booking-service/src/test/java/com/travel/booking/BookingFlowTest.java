package com.travel.booking;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.booking.client.CatalogClient;
import com.travel.booking.client.CatalogClient.DestinationInfo;
import com.travel.booking.client.CatalogClient.PackageInfo;
import com.travel.booking.payment.PaymentGateway;
import com.travel.booking.service.BookingService;
import com.travel.common.AuthUser;
import com.travel.common.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:booking",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.jwt.secret=dGVzdC1vbmx5LXNlY3JldC10ZXN0LW9ubHktc2VjcmV0LTEyMzQ=",
        "app.internal-key=test-key",
        "app.payments.mode=none"
})
@AutoConfigureMockMvc
class BookingFlowTest {

    private static final AuthUser ASHA = new AuthUser(1L, "asha@example.com", "Asha Rao", "CUSTOMER");
    private static final AuthUser OTHER = new AuthUser(2L, "other@example.com", "Other User", "CUSTOMER");
    private static final AuthUser ADMIN = new AuthUser(3L, "admin@example.com", "Admin", "ADMIN");

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtService jwt;
    @Autowired
    ObjectMapper json;
    @Autowired
    BookingService service;
    @MockBean
    CatalogClient catalog;
    @MockBean
    PaymentGateway payments;

    @BeforeEach
    void setUp() {
        when(catalog.reserve(anyLong(), anyInt())).thenReturn(new PackageInfo(
                5L, "Tea country walks", "4 days", new BigDecimal("18900.50"), 10, new DestinationInfo("Munnar")));
        when(payments.mode()).thenReturn("stripe");
        when(payments.create(anyLong(), any())).thenReturn("pi_1");
        when(payments.clientSecret(anyString())).thenReturn("secret");
    }

    @Test
    void serverSetsTheOwnerPriceAndStatus() throws Exception {
        mvc.perform(as(ASHA, post("/api/bookings")).contentType(MediaType.APPLICATION_JSON).content("""
                        {"packageId":5,"travellers":2,"travelDate":"%s","userId":99,"totalAmount":1,"status":"CONFIRMED"}"""
                        .formatted(LocalDate.now().plusDays(20))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.totalAmount").value(37801.0))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void bookingIsConfirmedOnlyWhenTheProviderSaysPaid() throws Exception {
        long id = book();
        mvc.perform(as(ASHA, post("/api/payments/booking/" + id + "/confirm"))).andExpect(status().isConflict());
        mvc.perform(as(ASHA, post("/api/payments/booking/" + id + "/start"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.clientSecret").value("secret"));
        verify(payments).create(eq(id), argThat(a -> a.compareTo(new BigDecimal("37801")) == 0));

        mvc.perform(as(ASHA, post("/api/payments/booking/" + id + "/confirm")))
                .andExpect(status().isPaymentRequired());

        when(payments.isPaid("pi_1")).thenReturn(true);
        mvc.perform(as(ASHA, post("/api/payments/booking/" + id + "/confirm"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void cancellingRefundsAndReturnsSeatsOnce() throws Exception {
        long id = book();
        mvc.perform(as(ASHA, post("/api/payments/booking/" + id + "/start")));
        when(payments.isPaid("pi_1")).thenReturn(true);
        mvc.perform(as(ASHA, post("/api/payments/booking/" + id + "/confirm"))).andExpect(status().isOk());

        for (int i = 0; i < 2; i++) {
            mvc.perform(as(ASHA, put("/api/bookings/" + id + "/cancel"))).andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("CANCELLED"));
        }
        verify(payments, times(1)).refundOrVoid("pi_1");
        verify(catalog, times(1)).release(5L, 2);
    }

    @Test
    void otherPeoplesBookingsAreHidden() throws Exception {
        long id = book();
        mvc.perform(as(OTHER, get("/api/bookings/" + id))).andExpect(status().isNotFound());
        mvc.perform(as(OTHER, put("/api/bookings/" + id + "/cancel"))).andExpect(status().isNotFound());
        mvc.perform(as(ADMIN, get("/api/bookings/" + id))).andExpect(status().isOk());
        verify(catalog, never()).release(anyLong(), anyInt());
    }

    @Test
    void onlyAdminsListEveryBooking() throws Exception {
        mvc.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
        mvc.perform(as(ASHA, get("/api/bookings"))).andExpect(status().isForbidden());
        mvc.perform(as(ADMIN, get("/api/bookings"))).andExpect(status().isOk());
    }

    @Test
    void unpaidBookingExpiresAndReturnsItsSeats() throws Exception {
        long id = book();
        service.settleUnpaid(id);
        mvc.perform(as(ASHA, get("/api/bookings/" + id))).andExpect(jsonPath("$.status").value("EXPIRED"));
        verify(catalog).release(5L, 2);
    }

    @Test
    void pastTravelDateIsRejected() throws Exception {
        mvc.perform(as(ASHA, post("/api/bookings")).contentType(MediaType.APPLICATION_JSON)
                        .content(request(LocalDate.now().minusDays(1))))
                .andExpect(status().isBadRequest());
    }

    private long book() throws Exception {
        String body = mvc.perform(as(ASHA, post("/api/bookings")).contentType(MediaType.APPLICATION_JSON)
                        .content(request(LocalDate.now().plusDays(20))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    private static String request(LocalDate date) {
        return "{\"packageId\":5,\"travellers\":2,\"travelDate\":\"" + date + "\"}";
    }

    private MockHttpServletRequestBuilder as(AuthUser user, MockHttpServletRequestBuilder request) {
        return request.header("Authorization", "Bearer " + jwt.issue(user));
    }
}
