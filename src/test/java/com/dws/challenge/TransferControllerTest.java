package com.dws.challenge;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

import com.dws.challenge.domain.Account;
import com.dws.challenge.service.AccountsService;
import com.dws.challenge.service.NotificationService;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@WebAppConfiguration
class TransferControllerTest {

  private MockMvc mockMvc;

  @Autowired
  private AccountsService accountsService;

  @Autowired
  private WebApplicationContext webApplicationContext;

  @MockBean
  private NotificationService notificationService;

  @BeforeEach
  void setUp() {
    mockMvc = webAppContextSetup(webApplicationContext).build();
    accountsService.getAccountsRepository().clearAccounts();
    accountsService.createAccount(new Account("A", new BigDecimal("100")));
    accountsService.createAccount(new Account("B", new BigDecimal("50")));
  }

  @Test
  void transfer_ok() throws Exception {
    perform("{\"accountFromId\":\"A\",\"accountToId\":\"B\",\"amount\":25}")
        .andExpect(status().isOk());
  }

  @Test
  void transfer_insufficientFunds_isBadRequest() throws Exception {
    perform("{\"accountFromId\":\"A\",\"accountToId\":\"B\",\"amount\":500}")
        .andExpect(status().isBadRequest());
  }

  @Test
  void transfer_negativeAmount_isBadRequest() throws Exception {
    perform("{\"accountFromId\":\"A\",\"accountToId\":\"B\",\"amount\":-1}")
        .andExpect(status().isBadRequest());
  }

  @Test
  void transfer_missingFields_isBadRequest() throws Exception {
    perform("{\"accountFromId\":\"A\"}").andExpect(status().isBadRequest());
  }

  private org.springframework.test.web.servlet.ResultActions perform(String json) throws Exception {
    return mockMvc.perform(post("/v1/accounts/transfer")
        .contentType(MediaType.APPLICATION_JSON).content(json));
  }
}
