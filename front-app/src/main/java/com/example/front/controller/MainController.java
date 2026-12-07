package com.example.front.controller;

import com.example.front.dto.CashAction;
import com.example.front.service.FrontService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.time.LocalDate;

@Slf4j
@Controller
@RequiredArgsConstructor
public class MainController {

    private final FrontService frontService;

    @GetMapping
    public String index() {
        return "redirect:/account";
    }

    @GetMapping("/account")
    public String getAccount(Model model, Principal principal) {
        log.info("Getting user account by login {}.", principal.getName());
        frontService.getAccount(model, principal.getName());
        return "main";
    }

    @PostMapping("/account")
    public String editAccount(Model model,
                              @RequestParam("name") String name,
                              @RequestParam("birthdate")
                              @DateTimeFormat(pattern = "dd.MM.yyyy") LocalDate birthdate,
                              Principal principal) {
        log.info("Updating user account by login {}.", principal.getName());
        frontService.editAccount(model, name, birthdate, principal.getName());
        return "main";
    }

    @PostMapping("/cash")
    public String editCash(Model model,
                           @RequestParam("value") int value,
                           @RequestParam("action") CashAction cashAction,
                           Principal principal) {
        log.info("Cash process by user with login {} has started.", principal.getName());
        frontService.editCash(model, value, cashAction);
        return "main";
    }

    @PostMapping("/transfer")
    public String transfer(Model model,
                           @RequestParam("value") int value,
                           @RequestParam("login") String recipientLogin,
                           Principal principal) {
        log.info("Transfer by user with login {} has started.", principal.getName());
        frontService.transfer(model, value, recipientLogin);
        return "main";
    }
}
