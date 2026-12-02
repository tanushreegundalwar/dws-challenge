package com.dws.challenge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.dws.challenge.domain.Account;
import com.dws.challenge.domain.TransferRequest;
import com.dws.challenge.exception.TransferException;
import com.dws.challenge.service.AccountsService;
import com.dws.challenge.service.NotificationService;
import java.math.BigDecimal;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

@SpringBootTest
class AccountsServiceTransferTest {

  @Autowired
  private AccountsService accountsService;

  @MockBean
  private NotificationService notificationService;

  @BeforeEach
  void setUp() {
    accountsService.getAccountsRepository().clearAccounts();
    accountsService.createAccount(new Account("A", new BigDecimal("100")));
    accountsService.createAccount(new Account("B", new BigDecimal("50")));
  }

  @Test
  void transfer_movesMoneyAndNotifiesBothHolders() {
    accountsService.transfer(request("A", "B", "30"));

    assertThat(balance("A")).isEqualByComparingTo("70");
    assertThat(balance("B")).isEqualByComparingTo("80");
    verify(notificationService).notifyAboutTransfer(accountsService.getAccount("A"),
        "Transferred 30 to account B");
    verify(notificationService).notifyAboutTransfer(accountsService.getAccount("B"),
        "Received 30 from account A");
  }

  @Test
  void transfer_failsOnInsufficientFunds() {
    assertThatThrownBy(() -> accountsService.transfer(request("A", "B", "100.01")))
        .isInstanceOf(TransferException.class)
        .hasMessageContaining("Insufficient funds");

    assertThat(balance("A")).isEqualByComparingTo("100");
    assertThat(balance("B")).isEqualByComparingTo("50");
    verify(notificationService, never()).notifyAboutTransfer(any(), anyString());
  }

  @Test
  void transfer_failsOnNonPositiveAmount() {
    assertThatThrownBy(() -> accountsService.transfer(request("A", "B", "0")))
        .isInstanceOf(TransferException.class);
    assertThatThrownBy(() -> accountsService.transfer(request("A", "B", "-5")))
        .isInstanceOf(TransferException.class);
  }

  @Test
  void transfer_failsOnSameAccount() {
    assertThatThrownBy(() -> accountsService.transfer(request("A", "A", "10")))
        .isInstanceOf(TransferException.class);
  }

  @Test
  void transfer_failsOnUnknownAccount() {
    assertThatThrownBy(() -> accountsService.transfer(request("A", "nope", "10")))
        .isInstanceOf(TransferException.class)
        .hasMessageContaining("does not exist");
    assertThat(balance("A")).isEqualByComparingTo("100");
  }

  @Test
  void concurrentOppositeTransfers_neitherDeadlockNorCorruptBalances() throws Exception {
    int perDirection = 500;
    ExecutorService pool = Executors.newFixedThreadPool(16);
    for (int i = 0; i < perDirection; i++) {
      pool.submit(() -> accountsService.transfer(request("A", "B", "1")));
      pool.submit(() -> accountsService.transfer(request("B", "A", "1")));
    }
    pool.shutdown();

    assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).as("finished without deadlock").isTrue();
    assertThat(balance("A")).isEqualByComparingTo("100");
    assertThat(balance("B")).isEqualByComparingTo("50");
  }

  @Test
  void concurrentTransfersOutOfOneAccount_neverGoNegative() throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(16);
    for (int i = 0; i < 300; i++) {
      pool.submit(() -> {
        try {
          accountsService.transfer(request("A", "B", "1"));
        } catch (TransferException expected) {
          // insufficient funds once A is drained
        }
      });
    }
    pool.shutdown();

    assertThat(pool.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
    assertThat(balance("A")).isEqualByComparingTo("0");
    assertThat(balance("B")).isEqualByComparingTo("150");
  }

  private BigDecimal balance(String id) {
    return accountsService.getAccount(id).getBalance();
  }

  private static TransferRequest request(String from, String to, String amount) {
    TransferRequest r = new TransferRequest();
    r.setAccountFromId(from);
    r.setAccountToId(to);
    r.setAmount(new BigDecimal(amount));
    return r;
  }
}
