package com.example.front.controller;

import com.example.front.dto.CashAction;
import com.example.front.service.FrontService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.ui.Model;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(MainController.class)
class MainControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FrontService frontService;

    @Test
    @WithMockUser(username = "ivanov")
    void index_shouldRedirectToAccount() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/account"));
    }

    @Test
    @WithMockUser(username = "ivanov")
    void getAccount_shouldReturnMainView() throws Exception {
        mockMvc.perform(get("/account"))
                .andExpect(status().isOk())
                .andExpect(view().name("main"));

        verify(frontService).getAccount(any(Model.class), eq("ivanov"));
    }

    @Test
    void getAccount_shouldReturn401WithoutAuth() throws Exception {
        mockMvc.perform(get("/account"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "ivanov")
    void editAccount_shouldCallServiceAndReturnMain() throws Exception {
        mockMvc.perform(post("/account")
                        .with(csrf())
                        .param("name", "Иванов Иван Иванович")
                        .param("birthdate", "01.01.2001"))
                .andExpect(status().isOk())
                .andExpect(view().name("main"));

        verify(frontService).editAccount(
                any(Model.class),
                eq("Иванов Иван Иванович"),
                eq(LocalDate.of(2001, 1, 1)),
                eq("ivanov"));
    }

    @Test
    @WithMockUser(username = "ivanov")
    void editCash_shouldCallServiceAndReturnMain() throws Exception {
        mockMvc.perform(post("/cash")
                        .with(csrf())
                        .param("value", "500")
                        .param("action", "PUT"))
                .andExpect(status().isOk())
                .andExpect(view().name("main"));

        verify(frontService).editCash(
                any(Model.class), eq(500), eq(CashAction.PUT));
    }

    @Test
    @WithMockUser(username = "ivanov")
    void editCash_shouldHandleGetAction() throws Exception {
        mockMvc.perform(post("/cash")
                        .with(csrf())
                        .param("value", "300")
                        .param("action", "GET"))
                .andExpect(status().isOk());

        verify(frontService).editCash(
                any(Model.class), eq(300), eq(CashAction.GET));
    }

    @Test
    @WithMockUser(username = "ivanov")
    void transfer_shouldCallServiceAndReturnMain() throws Exception {
        mockMvc.perform(post("/transfer")
                        .with(csrf())
                        .param("value", "100")
                        .param("login", "petrov"))
                .andExpect(status().isOk())
                .andExpect(view().name("main"));

        verify(frontService).transfer(
                any(Model.class), eq(100), eq("petrov"));
    }
}