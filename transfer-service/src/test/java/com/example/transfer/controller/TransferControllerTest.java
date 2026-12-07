package com.example.transfer.controller;

import com.example.transfer.dto.TransferRequest;
import com.example.transfer.dto.TransferResponse;
import com.example.transfer.service.TransferService;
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

@WebMvcTest(TransferController.class)
@Import(com.example.transfer.config.SecurityConfig.class)
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private TransferService transferService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void transfer_shouldReturnResponse() throws Exception {
        TransferRequest request = new TransferRequest("petrov", 100);
        TransferResponse response = new TransferResponse(
                "ivanov", "petrov", 100, "Transferred 100 rubles to client petrov");

        when(transferService.transfer(eq("ivanov"), any(TransferRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/transfer")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.senderLogin").value("ivanov"))
                .andExpect(jsonPath("$.recipientLogin").value("petrov"))
                .andExpect(jsonPath("$.amount").value(100))
                .andExpect(jsonPath("$.message").value("Transferred 100 rubles to client petrov"));
    }

    @Test
    void transfer_shouldReturn401WithoutToken() throws Exception {
        TransferRequest request = new TransferRequest("petrov", 100);

        mockMvc.perform(post("/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void transfer_shouldReturn400WhenRecipientBlank() throws Exception {
        TransferRequest invalid = new TransferRequest("", 100);

        mockMvc.perform(post("/transfer")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void transfer_shouldReturn400WhenAmountNull() throws Exception {
        TransferRequest invalid = new TransferRequest("petrov", null);

        mockMvc.perform(post("/transfer")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void transfer_shouldReturn400WhenAmountNotPositive() throws Exception {
        TransferRequest invalid = new TransferRequest("petrov", 0);

        mockMvc.perform(post("/transfer")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void transfer_shouldReturn400OnSelfTransfer() throws Exception {
        TransferRequest request = new TransferRequest("ivanov", 100);

        when(transferService.transfer(eq("ivanov"), any(TransferRequest.class)))
                .thenThrow(new IllegalStateException("You can't transfer money to yourself"));

        mockMvc.perform(post("/transfer")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("You can't transfer money to yourself"));
    }

    @Test
    void transfer_shouldReturn400OnInsufficientFunds() throws Exception {
        TransferRequest request = new TransferRequest("petrov", 1000);

        when(transferService.transfer(eq("ivanov"), any(TransferRequest.class)))
                .thenThrow(new IllegalStateException("Insufficient funds in the account"));

        mockMvc.perform(post("/transfer")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Insufficient funds in the account"));
    }
}