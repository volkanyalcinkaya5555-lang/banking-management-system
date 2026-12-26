package com.aldervale.banking.controller;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** Exercises the HTTP API with the real security rules and the demo data. Each test is rolled back. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:api;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@Transactional
class BankingApiTest {

    private static final String EMMA_CHECKING = "1048273956";
    private static final String LIAM_CHECKING = "2093847561";

    @Autowired
    private MockMvc mvc;

    @Test
    void customerCanRegisterLogInAndOpenAnAccount() throws Exception {
        mvc.perform(json(post("/api/auth/register"), """
                        {"fullName":"Nora Field","email":"nora@example.com","password":"Secret123"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        MockHttpSession session = logIn("nora@example.com", "Secret123");

        mvc.perform(json(post("/api/accounts"), """
                        {"type":"CHECKING"}""").session(session))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balance").value(0.0));
        mvc.perform(get("/api/accounts").session(session)).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void registrationReportsEveryInvalidField() throws Exception {
        mvc.perform(json(post("/api/auth/register"), """
                        {"fullName":"","email":"nope","password":"short"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf())
                        .param("email", "emma@aldervale.example").param("password", "wrong"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Incorrect email or password"));
    }

    @Test
    void apiRequiresLoginCsrfTokenAndMatchingRole() throws Exception {
        mvc.perform(get("/api/accounts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/users").with(emma())).andExpect(status().isForbidden());
        mvc.perform(get("/api/accounts").with(admin())).andExpect(status().isForbidden());
        mvc.perform(post("/api/accounts").with(emma())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"CHECKING\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void transferIsValidatedAndRecorded() throws Exception {
        mvc.perform(json(post("/api/transfers"), transferBody("25.00")).with(emma()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("TRANSFER_OUT"))
                .andExpect(jsonPath("$.counterpartyName").value("Liam Brooks"));

        mvc.perform(json(post("/api/transfers"), transferBody("999999.99")).with(emma()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Insufficient funds for this transaction"));

        for (String amount : new String[] {"-5", "0", "1.234", "1000000"}) {
            mvc.perform(json(post("/api/transfers"), transferBody(amount)).with(emma()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.amount").exists());
        }
    }

    @Test
    void historyIsPagedFilteredAndPrivate() throws Exception {
        mvc.perform(get("/api/transactions").param("type", "DEPOSIT").param("size", "3").with(emma()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.content[*].type", everyItem(is("DEPOSIT"))));
        mvc.perform(get("/api/transactions").param("accountNumber", LIAM_CHECKING).with(emma()))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/transactions").param("page", "2147483647").param("size", "100").with(emma()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void analyticsReturnsSixMonths() throws Exception {
        mvc.perform(get("/api/analytics/cash-flow").with(emma()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(6)));
        mvc.perform(get("/api/analytics/monthly-summary").param("month", "not-a-month").with(emma()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/analytics/monthly-summary").param("month", "-999999999-01").with(emma()))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void frozenAccountCannotSendMoney() throws Exception {
        mvc.perform(json(patch("/api/admin/accounts/" + EMMA_CHECKING), """
                        {"status":"FROZEN"}""").with(admin()))
                .andExpect(status().isOk());

        mvc.perform(json(post("/api/transfers"), transferBody("1.00")).with(emma()))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value("Account ending in 3956 is frozen"));
    }

    @Test
    void disablingAUserEndsTheirSessionAndBlocksLogin() throws Exception {
        MockHttpSession session = logIn("liam@aldervale.example", "Demo123!");
        String users = mvc.perform(get("/api/admin/users").with(admin()))
                .andReturn().getResponse().getContentAsString();
        Integer liamId = com.jayway.jsonpath.JsonPath.<java.util.List<Integer>>read(users,
                "$[?(@.email=='liam@aldervale.example')].id").getFirst();

        mvc.perform(json(patch("/api/admin/users/" + liamId), """
                        {"enabled":false}""").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        mvc.perform(get("/api/accounts").session(session)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").with(csrf())
                        .param("email", "liam@aldervale.example").param("password", "wrong"))
                .andExpect(jsonPath("$.detail").value("Incorrect email or password"));
        mvc.perform(post("/api/auth/login").with(csrf())
                        .param("email", "liam@aldervale.example").param("password", "Demo123!"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("This user has been disabled. Please contact support."));
    }

    private MockHttpSession logIn(String email, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/auth/login").with(csrf())
                        .param("email", email).param("password", password))
                .andExpect(status().isNoContent())
                .andReturn().getRequest().getSession(false);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static String transferBody(String amount) {
        return """
                {"fromAccountNumber":"%s","toAccountNumber":"%s","amount":%s,"category":"DINING"}"""
                .formatted(EMMA_CHECKING, LIAM_CHECKING, amount);
    }

    private static RequestPostProcessor emma() {
        return user("emma@aldervale.example").roles("CUSTOMER");
    }

    private static RequestPostProcessor admin() {
        return user("admin@aldervale.example").roles("ADMIN");
    }
}
