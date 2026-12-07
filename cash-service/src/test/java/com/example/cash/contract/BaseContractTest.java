package com.example.cash.contract;

import com.example.cash.config.SecurityConfig;
import com.example.cash.controller.CashController;
import com.example.cash.dto.CashAction;
import com.example.cash.dto.CashRequest;
import com.example.cash.dto.CashResponse;
import com.example.cash.service.CashService;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static io.restassured.module.mockmvc.RestAssuredMockMvc.given;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

@WebMvcTest(controllers = CashController.class)
@Import(SecurityConfig.class)
public abstract class BaseContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CashService cashService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setup() {
        when(cashService.process(eq("ivanov"), any(CashRequest.class)))
                .thenAnswer(inv -> {
                    CashRequest req = inv.getArgument(1);
                    return new CashResponse("ivanov", req.action(), req.amount(),
                            req.action() == CashAction.PUT ? "credited" : "withdrawn");
                });

        RestAssuredMockMvc.mockMvc(mockMvc);
        RestAssuredMockMvc.requestSpecification = given()
                .postProcessors(
                        jwt()
                                .jwt(j -> j.claim("preferred_username", "ivanov"))
                                .authorities(() -> "ROLE_access-cash-service")
                );
    }
}