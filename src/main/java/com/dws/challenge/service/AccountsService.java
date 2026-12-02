package com.dws.challenge.service;

import com.dws.challenge.domain.Account;
import com.dws.challenge.domain.TransferRequest;
import com.dws.challenge.exception.TransferException;
import com.dws.challenge.repository.AccountsRepository;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class AccountsService {

  @Getter
  private final AccountsRepository accountsRepository;

  private final NotificationService notificationService;

  @Autowired
  public AccountsService(AccountsRepository accountsRepository, NotificationService notificationService) {
    this.accountsRepository = accountsRepository;
    this.notificationService = notificationService;
  }

  public void createAccount(Account account) {
    this.accountsRepository.createAccount(account);
  }

  public Account getAccount(String accountId) {
    return this.accountsRepository.getAccount(accountId);
  }


  public void transfer(TransferRequest request) {
    BigDecimal amount = request.getAmount();
    if (amount == null || amount.signum() <= 0) {
      throw new TransferException("Transfer amount must be positive.");
    }
    if (request.getAccountFromId().equals(request.getAccountToId())) {
      throw new TransferException("Cannot transfer to the same account.");
    }

    Account from = findAccount(request.getAccountFromId());
    Account to = findAccount(request.getAccountToId());

    // locking in the same id order, so two opposite transfers can never deadlock
    Account first = from.getAccountId().compareTo(to.getAccountId()) < 0 ? from : to;
    Account second = (first == from) ? to : from;

    synchronized (first) {
      synchronized (second) {
        if (from.getBalance().compareTo(amount) < 0) {
          throw new TransferException("Insufficient funds in account " + from.getAccountId());
        }
        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));
      }
    }

    // Outside the locks as we dont want a slow notification to block other transfers.
    notificationService.notifyAboutTransfer(from,
            "Transferred " + amount + " to account " + to.getAccountId());
    notificationService.notifyAboutTransfer(to,
            "Received " + amount + " from account " + from.getAccountId());
  }

  private Account findAccount(String accountId) {
    Account account = accountsRepository.getAccount(accountId);
    if (account == null) {
      throw new TransferException("Account id " + accountId + " does not exist!");
    }
    return account;
  }
}


