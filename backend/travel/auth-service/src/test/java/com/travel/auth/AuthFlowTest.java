package com.travel.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.travel.auth.service.EmailService;
import com.travel.common.JwtService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:auth",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "app.jwt.secret=dGVzdC1vbmx5LXNlY3JldC10ZXN0LW9ubHktc2VjcmV0LTEyMzQ=",
        "app.admin.email=admin@example.com",
        "app.admin.password=admin-password"
})
@AutoConfigureMockMvc
class AuthFlowTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtService jwtService;
    @Autowired
    ObjectMapper json;
    @MockBean
    EmailService emailService;

    @Test
    void signUpCannotCreateAnAdmin() throws Exception {
        String body = send("/api/auth/register", """
                {"firstName":"Eve","lastName":"X","email":"eve@example.com","password":"password1","role":"ADMIN"}""")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).get("accessToken").asText();
        assertThat(jwtService.parse(token).orElseThrow().role()).isEqualTo("CUSTOMER");
    }

    @Test
    void configuredAdminCanLogIn() throws Exception {
        String body = login("admin@example.com", "admin-password").andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).get("accessToken").asText();
        assertThat(jwtService.parse(token).orElseThrow().isAdmin()).isTrue();
    }

    @Test
    void duplicateEmailIsRejectedWhateverItsCase() throws Exception {
        register("dup@example.com").andExpect(status().isCreated());
        register("DUP@example.com").andExpect(status().isConflict());
    }

    @Test
    void wrongPasswordAndUnknownEmailLookTheSame() throws Exception {
        register("known@example.com");
        for (String email : new String[]{"known@example.com", "unknown@example.com"}) {
            login(email, "wrong-password").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Email or password is incorrect."));
        }
    }

    @Test
    void shortPasswordIsRejected() throws Exception {
        send("/api/auth/register", """
                {"firstName":"A","lastName":"B","email":"short@example.com","password":"123"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.password").exists());
    }

    @Test
    void resetLinkWorksOnce() throws Exception {
        register("reset@example.com");
        send("/api/auth/forgot-password", "{\"email\":\"reset@example.com\"}").andExpect(status().isOk());
        ArgumentCaptor<String> token = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendResetEmail(eq("reset@example.com"), token.capture());

        String body = "{\"token\":\"" + token.getValue() + "\",\"newPassword\":\"new-password\"}";
        send("/api/auth/reset-password", body).andExpect(status().isOk());
        send("/api/auth/reset-password", body).andExpect(status().isBadRequest());
        login("reset@example.com", "new-password").andExpect(status().isOk());
    }

    @Test
    void forgotPasswordDoesNotRevealUnknownEmails() throws Exception {
        send("/api/auth/forgot-password", "{\"email\":\"nobody@example.com\"}").andExpect(status().isOk());
        verify(emailService, never()).sendResetEmail(any(), any());
    }

    private ResultActions register(String email) throws Exception {
        return send("/api/auth/register",
                "{\"firstName\":\"A\",\"lastName\":\"B\",\"email\":\"" + email + "\",\"password\":\"password1\"}");
    }

    private ResultActions login(String email, String password) throws Exception {
        return send("/api/auth/login", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
    }

    private ResultActions send(String url, String body) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
