package com.example.cash.service;

import com.example.cash.dto.CashRequest;
import com.example.cash.dto.CashResponse;

public interface CashService {

    CashResponse process(String login, CashRequest cashRequest);
}
