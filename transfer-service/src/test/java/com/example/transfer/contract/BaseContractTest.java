package com.example.transfer.contract;

import com.example.transfer.config.SecurityConfig;
import com.example.transfer.controller.TransferController;
import com.example.transfer.dto.TransferRequest;
import com.example.transfer.dto.TransferResponse;
import com.example.transfer.service.TransferService;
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

@WebMvcTest(controllers = TransferController.class)
@Import(SecurityConfig.class)
public abstract class BaseContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransferService transferService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setup() {
        when(transferService.transfer(eq("ivanov"), any(TransferRequest.class)))
                .thenAnswer(inv -> {
                    TransferRequest req = inv.getArgument(1);
                    return new TransferResponse(
                            "ivanov",
                            req.recipientLogin(),
                            req.amount(),
                            "Transferred %d rubles to client %s"
                                    .formatted(req.amount(), req.recipientLogin()));
                });

        RestAssuredMockMvc.mockMvc(mockMvc);
        RestAssuredMockMvc.requestSpecification = given()
                .postProcessors(
                        jwt()
                                .jwt(j -> j.claim("preferred_username", "ivanov"))
                                .authorities(() -> "ROLE_access-transfer-service")
                );
    }
}