package com.example.front.service;

import com.example.front.dto.CashAction;
import org.springframework.ui.Model;

import java.time.LocalDate;

public interface FrontService {

    void getAccount(Model model, String login);

    void editAccount(Model model, String name, LocalDate birthdate, String login);

    void editCash(Model model, int value, CashAction cashAction);

    void transfer(Model model, int value, String recipientLogin);
}
