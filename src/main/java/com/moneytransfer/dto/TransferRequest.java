package com.moneytransfer.dto;

import java.math.BigDecimal;

public class TransferRequest {
    private String from;
    private String to;
    private BigDecimal amount;

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
