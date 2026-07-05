package com.moneytransfer.service;

import com.moneytransfer.exception.InsufficientFundsException;
import com.moneytransfer.model.Account;
import com.moneytransfer.repository.InMemoryAccountRepository;

import java.math.BigDecimal;


public class MoneyTransferService {

    private final InMemoryAccountRepository repository;

    public MoneyTransferService(InMemoryAccountRepository repository) {
        this.repository = repository;
    }

    public void deposit(String accountId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive.");
        }
        Account account = repository.findById(accountId);
        synchronized (account) {
            account.setBalance(account.getBalance().add(amount));
        }
    }

    public void withdraw(String accountId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Withdraw amount must be positive.");
        }
        Account account = repository.findById(accountId);
        synchronized (account) {
            if (account.getBalance().compareTo(amount) < 0) {
                throw new InsufficientFundsException("Insufficient funds in account " + accountId);
            }
            account.setBalance(account.getBalance().subtract(amount));
        }
    }

    public void transfer(String fromAccountId, String toAccountId, BigDecimal amount) {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Transfer amount must be positive.");
        }
        if (fromAccountId.equals(toAccountId)) {
            throw new IllegalArgumentException("Cannot transfer to the same account.");
        }

        Account from = repository.findById(fromAccountId);
        Account to = repository.findById(toAccountId);

        Account firstLock = from.getId().compareTo(to.getId()) < 0 ? from : to;
        Account secondLock = firstLock == from ? to : from;

        synchronized (firstLock) {
            synchronized (secondLock) {
                if (from.getBalance().compareTo(amount) < 0) {
                    throw new InsufficientFundsException(
                            "Insufficient funds in account " + from.getId()
                    );
                }
                from.setBalance(from.getBalance().subtract(amount));
                to.setBalance(to.getBalance().add(amount));
            }
        }
    }
}
