package com.moneytransfer.service;

import com.moneytransfer.model.Account;
import com.moneytransfer.repository.InMemoryAccountRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;


class MoneyTransferConcurrencyTest {

    @Test
    void shouldHandleConcurrentTransfersWithoutRaceConditions() throws InterruptedException {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        MoneyTransferService transferService = new MoneyTransferService(repository);

        BigDecimal startingBalanceA = new BigDecimal("5000.00");
        BigDecimal startingBalanceB = new BigDecimal("0.00");
        BigDecimal transferAmount = new BigDecimal("10.00");
        int numberOfThreads = 100;

        Account accountA = new Account("stress-A", "Alice", startingBalanceA);
        Account accountB = new Account("stress-B", "Bob", startingBalanceB);
        repository.save(accountA);
        repository.save(accountB);

        ExecutorService executor = Executors.newFixedThreadPool(20);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(numberOfThreads);

        for (int i = 0; i < numberOfThreads; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await();
                    transferService.transfer(accountA.getId(), accountB.getId(), transferAmount);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        boolean completed = doneLatch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        assertEquals(true, completed, "All transfers shouls end in 10 seconds");

        BigDecimal expectedFinalA = startingBalanceA.subtract(transferAmount.multiply(new BigDecimal(numberOfThreads)));
        BigDecimal expectedFinalB = startingBalanceB.add(transferAmount.multiply(new BigDecimal(numberOfThreads)));

        Account finalA = repository.findById(accountA.getId());
        Account finalB = repository.findById(accountB.getId());

        assertEquals(expectedFinalA, finalA.getBalance(),
                "Account A's balance must reflect exactly 100 successful transfers");
        assertEquals(expectedFinalB, finalB.getBalance(),
                "Account B's balance must reflect exactly 100 successful transfers");

        BigDecimal totalBefore = startingBalanceA.add(startingBalanceB);
        BigDecimal totalAfter = finalA.getBalance().add(finalB.getBalance());
        assertEquals(totalBefore, totalAfter, "Total sum of the money should be saved");
    }
}
