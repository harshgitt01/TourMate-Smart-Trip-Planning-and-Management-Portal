package com.travel.catalog;

import com.travel.catalog.repository.TourPackageRepository;
import com.travel.common.AuthUser;
import com.travel.common.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:catalog",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.jwt.secret=dGVzdC1vbmx5LXNlY3JldC10ZXN0LW9ubHktc2VjcmV0LTEyMzQ=",
        "app.internal-key=test-key",
        "app.seed-demo-data=true"
})
@AutoConfigureMockMvc
class CatalogAccessTest {

    private static final String DESTINATION = """
            {"name":"Goa","country":"India","location":"Konkan","description":"Beaches"}""";

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtService jwt;
    @Autowired
    TourPackageRepository packages;

    @Test
    void anyoneCanBrowse() throws Exception {
        mvc.perform(get("/api/destinations")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Jaipur"));
        mvc.perform(get("/api/packages")).andExpect(status().isOk());
    }

    @Test
    void onlyAdminsCanChangeTheCatalog() throws Exception {
        mvc.perform(post("/api/destinations").contentType(MediaType.APPLICATION_JSON).content(DESTINATION))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/destinations").header("Authorization", bearer("CUSTOMER"))
                .contentType(MediaType.APPLICATION_JSON).content(DESTINATION)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/packages/1").header("Authorization", bearer("CUSTOMER")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/destinations").header("Authorization", bearer("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(DESTINATION)).andExpect(status().isCreated());
    }

    @Test
    void seatsCannotBeOversold() throws Exception {
        var tour = packages.findAll().get(0);
        int seats = tour.getAvailableSlots();
        String url = "/internal/packages/" + tour.getId();

        mvc.perform(post(url + "/reserve?seats=" + (seats + 1)).header("X-Internal-Key", "test-key"))
                .andExpect(status().isConflict());
        mvc.perform(post(url + "/reserve?seats=" + seats).header("X-Internal-Key", "test-key"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.availableSlots").value(0));
        mvc.perform(post(url + "/release?seats=" + seats).header("X-Internal-Key", "test-key"))
                .andExpect(status().isNoContent());
        assertThat(packages.findById(tour.getId()).orElseThrow().getAvailableSlots()).isEqualTo(seats);
    }

    @Test
    void seatChangesNeedTheServiceKey() throws Exception {
        mvc.perform(post("/internal/packages/1/reserve?seats=1").header("Authorization", bearer("ADMIN")))
                .andExpect(status().isForbidden());
    }

    private String bearer(String role) {
        return "Bearer " + jwt.issue(new AuthUser(1L, "user@example.com", "Test User", role));
    }
}
