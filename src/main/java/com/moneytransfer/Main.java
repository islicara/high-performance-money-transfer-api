package com.moneytransfer;

import com.google.gson.Gson;
import com.moneytransfer.dto.AmountRequest;
import com.moneytransfer.dto.CreateAccountRequest;
import com.moneytransfer.dto.ResponseMessage;
import com.moneytransfer.dto.TransferRequest;
import com.moneytransfer.exception.AccountNotFoundException;
import com.moneytransfer.exception.InsufficientFundsException;
import com.moneytransfer.model.Account;
import com.moneytransfer.repository.InMemoryAccountRepository;
import com.moneytransfer.service.MoneyTransferService;
import io.javalin.Javalin;
import io.javalin.http.Context;

import java.math.BigDecimal;

public class Main {

    public static void main(String[] args) {
        InMemoryAccountRepository repository = new InMemoryAccountRepository();
        MoneyTransferService transferService = new MoneyTransferService(repository);
        Gson gson = new Gson();

        Javalin app = Javalin.create().start(8081);

        app.post("/api/accounts", ctx -> {
            CreateAccountRequest body = gson.fromJson(ctx.body(), CreateAccountRequest.class);
            BigDecimal initial = body.getInitialBalance() != null ? body.getInitialBalance() : BigDecimal.ZERO;
            Account account = new Account(body.getOwnerName(), initial);
            repository.save(account);
            ctx.json(account);
        });

        app.get("/api/accounts/{id}", ctx -> {
            Account account = repository.findById(ctx.pathParam("id"));
            ctx.json(account);
        });

        app.get("/api/accounts", ctx -> ctx.json(repository.findAll()));

        app.post("/api/accounts/{id}/deposit", ctx -> {
            AmountRequest body = gson.fromJson(ctx.body(), AmountRequest.class);
            transferService.deposit(ctx.pathParam("id"), body.getAmount());
            ctx.json(new ResponseMessage("Deposit successful"));
        });

        app.post("/api/accounts/{id}/withdraw", ctx -> {
            AmountRequest body = gson.fromJson(ctx.body(), AmountRequest.class);
            transferService.withdraw(ctx.pathParam("id"), body.getAmount());
            ctx.json(new ResponseMessage("Withdrawal successful"));
        });

        app.post("/api/transfer", ctx -> {
            TransferRequest body = gson.fromJson(ctx.body(), TransferRequest.class);
            transferService.transfer(body.getFrom(), body.getTo(), body.getAmount());
            ctx.json(new ResponseMessage("Transfer successful"));
        });

        app.exception(InsufficientFundsException.class, (e, ctx) ->
                errorResponse(ctx, 400, e.getMessage()));

        app.exception(AccountNotFoundException.class, (e, ctx) ->
                errorResponse(ctx, 404, e.getMessage()));

        app.exception(IllegalArgumentException.class, (e, ctx) ->
                errorResponse(ctx, 400, e.getMessage()));

        app.exception(Exception.class, (e, ctx) ->
                errorResponse(ctx, 500, "Unexpected error: " + e.getMessage()));

        System.out.println("Money Transfer API is running in: http://localhost:8081");
    }

    private static void errorResponse(Context ctx, int status, String message) {
        ctx.status(status);
        ctx.json(new ResponseMessage(message));
    }
}
