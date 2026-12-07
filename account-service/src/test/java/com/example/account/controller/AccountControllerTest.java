package com.example.account.controller;

import com.example.account.config.SecurityConfig;
import com.example.account.dto.AccountDto;
import com.example.account.dto.BalanceOperationRequest;
import com.example.account.dto.EditAccountRequest;
import com.example.account.dto.ShortAccountDto;
import com.example.account.exception.InsufficientFundsException;
import com.example.account.service.AccountService;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AccountController.class)
@Import(SecurityConfig.class)
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private AccountDto sampleDto() {
        return new AccountDto(1L, "ivanov", "Иванов Иван",
                LocalDate.of(2001, 1, 1), 100);
    }

    @Test
    void getAccount_shouldReturnDto() throws Exception {
        when(accountService.getAccount("ivanov")).thenReturn(sampleDto());

        mockMvc.perform(get("/accounts/me")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("ivanov"))
                .andExpect(jsonPath("$.balance").value(100));
    }

    @Test
    void getAccount_shouldReturn401WithoutToken() throws Exception {
        mockMvc.perform(get("/accounts/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateAccount_shouldReturnUpdatedDto() throws Exception {
        EditAccountRequest request = new EditAccountRequest("Петров Пётр",
                LocalDate.of(1995, 5, 5));
        AccountDto updated = new AccountDto(1L, "ivanov", "Петров Пётр",
                LocalDate.of(1995, 5, 5), 100);

        when(accountService.updateAccount(any(EditAccountRequest.class), eq("ivanov")))
                .thenReturn(updated);

        mockMvc.perform(post("/accounts/me")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Петров Пётр"));
    }

    @Test
    void updateAccount_shouldReturn400WhenNameTooLong() throws Exception {
        EditAccountRequest invalid = new EditAccountRequest("x".repeat(256),
                LocalDate.of(1995, 5, 5));

        mockMvc.perform(post("/accounts/me")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAccountList_shouldReturnOthers() throws Exception {
        when(accountService.getAccountList("ivanov")).thenReturn(List.of(
                new ShortAccountDto(2L, "petrov", "Петров Пётр"),
                new ShortAccountDto(3L, "sidorov", "Сидоров Сидор")));

        mockMvc.perform(get("/accounts")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].login").value("petrov"));
    }

    @Test
    void debit_shouldReturn403WithoutServiceRole() throws Exception {
        BalanceOperationRequest request = new BalanceOperationRequest(50);

        mockMvc.perform(post("/accounts/petrov/debit")
                        .with(jwt().jwt(j -> j.claim("preferred_username", "ivanov")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void debit_shouldReturn200WithServiceRole() throws Exception {
        BalanceOperationRequest request = new BalanceOperationRequest(50);

        mockMvc.perform(post("/accounts/petrov/debit")
                        .with(jwt()
                                .jwt(j -> j.claim("preferred_username", "cash-service"))
                                .authorities(() -> "ROLE_access-account-service"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void debit_shouldReturn400WhenInsufficientFunds() throws Exception {
        BalanceOperationRequest request = new BalanceOperationRequest(50);
        doThrow(new InsufficientFundsException("Insufficient funds in the account"))
                .when(accountService).debit(eq("petrov"), any());

        mockMvc.perform(post("/accounts/petrov/debit")
                        .with(jwt()
                                .jwt(j -> j.claim("preferred_username", "cash-service"))
                                .authorities(() -> "ROLE_access-account-service"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void debit_shouldReturn400WhenAmountNotPositive() throws Exception {
        BalanceOperationRequest invalid = new BalanceOperationRequest(0);

        mockMvc.perform(post("/accounts/petrov/debit")
                        .with(jwt()
                                .jwt(j -> j.claim("preferred_username", "cash-service"))
                                .authorities(() -> "ROLE_access-account-service"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void credit_shouldReturn200WithServiceRole() throws Exception {
        BalanceOperationRequest request = new BalanceOperationRequest(50);

        mockMvc.perform(post("/accounts/petrov/credit")
                        .with(jwt()
                                .jwt(j -> j.claim("preferred_username", "transfer-service"))
                                .authorities(() -> "ROLE_access-account-service"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}