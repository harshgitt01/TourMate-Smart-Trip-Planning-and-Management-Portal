package com.travel.feedback;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.common.AuthUser;
import com.travel.common.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:feedback",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.jwt.secret=dGVzdC1vbmx5LXNlY3JldC10ZXN0LW9ubHktc2VjcmV0LTEyMzQ="
})
@AutoConfigureMockMvc
class ReviewAccessTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtService jwt;
    @Autowired
    ObjectMapper json;

    @Test
    void authorComesFromTheToken() throws Exception {
        review(1, 10, 5).andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.authorName").value("User 1"));
    }

    @Test
    void oneReviewPerTripAndValidRatingsOnly() throws Exception {
        review(1, 20, 4).andExpect(status().isCreated());
        review(1, 20, 1).andExpect(status().isConflict());
        review(1, 21, 6).andExpect(status().isBadRequest());
    }

    @Test
    void onlyTheAuthorOrAnAdminCanDelete() throws Exception {
        String body = review(1, 30, 3).andReturn().getResponse().getContentAsString();
        String url = "/api/reviews/" + json.readTree(body).get("id").asLong();
        mvc.perform(delete(url)).andExpect(status().isUnauthorized());
        mvc.perform(delete(url).header("Authorization", bearer(2, "CUSTOMER"))).andExpect(status().isForbidden());
        mvc.perform(delete(url).header("Authorization", bearer(9, "ADMIN"))).andExpect(status().isNoContent());
    }

    @Test
    void summaryIsPublicAndAveragesRatings() throws Exception {
        review(1, 40, 5);
        review(2, 40, 4);
        mvc.perform(get("/api/reviews/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.packageId == 40)].average").value(4.5));
        mvc.perform(get("/api/reviews/me")).andExpect(status().isUnauthorized());
    }

    private ResultActions review(long userId, long packageId, int rating) throws Exception {
        return mvc.perform(post("/api/reviews").header("Authorization", bearer(userId, "CUSTOMER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"packageId\":" + packageId + ",\"rating\":" + rating + ",\"comment\":\"Good trip\",\"userId\":99}"));
    }

    private String bearer(long id, String role) {
        return "Bearer " + jwt.issue(new AuthUser(id, "u" + id + "@example.com", "User " + id, role));
    }
}
