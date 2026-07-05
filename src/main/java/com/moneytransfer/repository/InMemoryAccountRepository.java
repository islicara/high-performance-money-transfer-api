package com.moneytransfer.repository;

import com.moneytransfer.exception.AccountNotFoundException;
import com.moneytransfer.model.Account;

import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;


public class InMemoryAccountRepository {

    private final ConcurrentHashMap<String, Account> accounts = new ConcurrentHashMap<>();

    public Account save(Account account) {
        accounts.put(account.getId(), account);
        return account;
    }

    public Account findById(String accountId) {
        Account account = accounts.get(accountId);
        if (account == null) {
            throw new AccountNotFoundException(accountId);
        }
        return account;
    }

    public Collection<Account> findAll() {
        return accounts.values();
    }

    public void deleteAll() {
        accounts.clear();
    }
}
