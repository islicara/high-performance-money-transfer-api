package com.moneytransfer.service;

import com.moneytransfer.exception.InsufficientFundsException;
import com.moneytransfer.model.Account;
import com.moneytransfer.repository.InMemoryAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;


class MoneyTransferServiceTest {

    private InMemoryAccountRepository repository;
    private MoneyTransferService transferService;

    private Account accountA;
    private Account accountB;

    @BeforeEach
    void setUp() {
        repository = new InMemoryAccountRepository();
        transferService = new MoneyTransferService(repository);

        accountA = new Account("acc-A", "Alice", new BigDecimal("100.00"));
        accountB = new Account("acc-B", "Bob", new BigDecimal("50.00"));

        repository.save(accountA);
        repository.save(accountB);
    }

    @Test
    void shouldTransferMoneySuccessfullyBetweenAccounts() {
        transferService.transfer(accountA.getId(), accountB.getId(), new BigDecimal("30.00"));

        Account updatedA = repository.findById(accountA.getId());
        Account updatedB = repository.findById(accountB.getId());

        assertEquals(new BigDecimal("70.00"), updatedA.getBalance());
        assertEquals(new BigDecimal("80.00"), updatedB.getBalance());
    }

    @Test
    void shouldFailWhenBalanceIsInsufficient() {
        InsufficientFundsException exception = assertThrows(
                InsufficientFundsException.class,
                () -> transferService.transfer(accountA.getId(), accountB.getId(), new BigDecimal("999.00"))
        );

        assertTrue(exception.getMessage().toLowerCase().contains("insufficient")
                || exception.getMessage().toLowerCase().contains("not enough"));

        assertEquals(new BigDecimal("100.00"), repository.findById(accountA.getId()).getBalance());
        assertEquals(new BigDecimal("50.00"), repository.findById(accountB.getId()).getBalance());
    }
}
