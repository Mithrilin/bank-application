package com.example.cash.controller;

import com.example.cash.dto.CashAction;
import com.example.cash.dto.CashRequest;
import com.example.cash.dto.CashResponse;
import com.example.cash.service.CashService;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CashController.class)
@Import(com.example.cash.config.SecurityConfig.class)
class CashControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private CashService cashService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void process_put_shouldReturnResponse() throws Exception {
        CashRequest request = new CashRequest(CashAction.PUT, 500);
        CashResponse response = new CashResponse("ivanov", CashAction.PUT, 500,
                "The account is credited with 500 rubles");

        when(cashService.process(eq("ivanov"), any(CashRequest.class))).thenReturn(response);

        mockMvc.perform(post("/cash")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("ivanov"))
                .andExpect(jsonPath("$.action").value("PUT"))
                .andExpect(jsonPath("$.amount").value(500))
                .andExpect(jsonPath("$.message").value("The account is credited with 500 rubles"));
    }

    @Test
    void process_get_shouldReturnResponse() throws Exception {
        CashRequest request = new CashRequest(CashAction.GET, 300);
        CashResponse response = new CashResponse("ivanov", CashAction.GET, 300,
                "300 rubles have been withdrawn from the account");

        when(cashService.process(eq("ivanov"), any(CashRequest.class))).thenReturn(response);

        mockMvc.perform(post("/cash")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.action").value("GET"))
                .andExpect(jsonPath("$.amount").value(300));
    }

    @Test
    void process_shouldReturn401WithoutToken() throws Exception {
        CashRequest request = new CashRequest(CashAction.PUT, 100);

        mockMvc.perform(post("/cash")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void process_shouldReturn400WhenActionNull() throws Exception {
        CashRequest invalid = new CashRequest(null, 100);

        mockMvc.perform(post("/cash")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void process_shouldReturn400WhenAmountNull() throws Exception {
        CashRequest invalid = new CashRequest(CashAction.PUT, null);

        mockMvc.perform(post("/cash")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void process_shouldReturn400WhenAmountNotPositive() throws Exception {
        CashRequest invalid = new CashRequest(CashAction.GET, 0);

        mockMvc.perform(post("/cash")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void process_shouldReturn400WhenAmountNegative() throws Exception {
        CashRequest invalid = new CashRequest(CashAction.GET, -50);

        mockMvc.perform(post("/cash")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void process_shouldReturn400OnInsufficientFunds() throws Exception {
        CashRequest request = new CashRequest(CashAction.GET, 1000);

        when(cashService.process(eq("ivanov"), any(CashRequest.class)))
                .thenThrow(new IllegalStateException("Insufficient funds in the account"));

        mockMvc.perform(post("/cash")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Insufficient funds in the account"));
    }
}