package com.moneytransfer.dto;

import java.math.BigDecimal;

public class CreateAccountRequest {
    private String ownerName;
    private BigDecimal initialBalance;

    public String getOwnerName() {
        return ownerName;
    }
    public BigDecimal getInitialBalance() {
        return initialBalance;
    }
}
