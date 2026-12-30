package com.ltweb.backend.dto.response;

import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Một trang đơn quản lý; {@code summary} tính trên toàn bộ đơn khớp bộ lọc. */
@Getter
public class BookingPageResponse extends PageResponse<List<BookingResponse>> {
  private final Summary summary;

  public BookingPageResponse(
      List<BookingResponse> data,
      int page,
      int size,
      long totalElements,
      int totalPages,
      Summary summary) {
    super(data, page, size, totalElements, totalPages);
    this.summary = summary;
  }

  @Data
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  public static class Summary {
    private long completed;
    private long refundRequested;

    /** Tổng tiền của đơn có trạng thái thanh toán PAID. */
    private BigDecimal paidAmount;
  }
}
