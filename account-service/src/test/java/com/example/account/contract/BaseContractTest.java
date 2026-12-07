package com.example.account.contract;

import com.example.account.config.SecurityConfig;
import com.example.account.controller.AccountController;
import com.example.account.dto.AccountDto;
import com.example.account.dto.EditAccountRequest;
import com.example.account.dto.ShortAccountDto;
import com.example.account.service.AccountService;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static io.restassured.module.mockmvc.RestAssuredMockMvc.given;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(controllers = AccountController.class)
@Import(SecurityConfig.class)
public abstract class BaseContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setup() {
        when(accountService.getAccount("ivanov")).thenReturn(
                new AccountDto(1L, "ivanov", "Иванов Иван",
                        LocalDate.of(2001, 1, 1), 100));

        when(accountService.getAccountList("ivanov")).thenReturn(List.of(
                new ShortAccountDto(2L, "petrov", "Петров Пётр"),
                new ShortAccountDto(3L, "sidorov", "Сидоров Сидор")));

        when(accountService.updateAccount(any(EditAccountRequest.class), eq("ivanov")))
                .thenReturn(new AccountDto(1L, "ivanov", "Иванов Иван Иванович",
                        LocalDate.of(2001, 1, 1), 100));

        RestAssuredMockMvc.mockMvc(mockMvc);
        RestAssuredMockMvc.requestSpecification = given()
                .postProcessors(
                        jwt()
                                .jwt(j -> j.claim("preferred_username", "ivanov"))
                                .authorities(() -> "ROLE_access-account-service")
                );
    }
}