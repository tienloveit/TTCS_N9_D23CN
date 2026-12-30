package com.ltweb.backend.dto.response;

import com.ltweb.backend.enums.BookingStatus;
import com.ltweb.backend.enums.PaymentMethod;
import com.ltweb.backend.enums.RefundGatewayStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Thông tin cần cho danh sách và chi tiết yêu cầu hoàn tiền tại quầy quản lý. */
public record RefundRequestResponse(
    Long bookingId,
    String bookingCode,
    BookingStatus status,
    String username,
    String movieName,
    String roomName,
    String branchName,
    LocalDateTime showtimeStart,
    PaymentMethod paymentMethod,
    BigDecimal totalAmount,
    BigDecimal refundAmount,
    String refundReason,
    String refundProcessNote,
    String refundProcessedByUsername,
    LocalDateTime refundProcessedAt,
    LocalDateTime refundedAt,
    RefundGatewayStatus refundGatewayStatus,
    String refundGatewayMessage) {}
