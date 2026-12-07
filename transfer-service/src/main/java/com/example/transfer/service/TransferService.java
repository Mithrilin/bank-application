package com.example.transfer.service;

import com.example.transfer.dto.TransferRequest;
import com.example.transfer.dto.TransferResponse;

public interface TransferService {

    TransferResponse transfer(String senderLogin, TransferRequest request);
}
