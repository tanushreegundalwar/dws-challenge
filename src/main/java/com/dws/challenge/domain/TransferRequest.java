package com.dws.challenge.domain;

import java.math.BigDecimal;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import lombok.Data;

@Data
public class TransferRequest {

  @NotEmpty
  private String accountFromId;

  @NotEmpty
  private String accountToId;

  @NotNull
  @Positive(message = "Transfer amount must be positive.")
  private BigDecimal amount;
}
