package com.ltweb.backend.dto.request;

import jakarta.validation.constraints.NotBlank;

public class VnpayTransactionQueryRequest {
  @NotBlank private String orderId;
  @NotBlank private String transactionDate;

  public String getOrderId() {
    return orderId;
  }

  public void setOrderId(String orderId) {
    this.orderId = orderId;
  }

  public String getTransactionDate() {
    return transactionDate;
  }

  public void setTransactionDate(String transactionDate) {
    this.transactionDate = transactionDate;
  }
}
