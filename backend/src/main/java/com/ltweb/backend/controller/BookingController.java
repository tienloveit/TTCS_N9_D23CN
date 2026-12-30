package com.ltweb.backend.controller;

import com.ltweb.backend.dto.request.ApplyPromotionRequest;
import com.ltweb.backend.dto.request.BookingSearchRequest;
import com.ltweb.backend.dto.request.CreateBookingRequest;
import com.ltweb.backend.dto.request.RefundDecisionRequest;
import com.ltweb.backend.dto.request.StaffBookingRequest;
import com.ltweb.backend.dto.response.ApiResponse;
import com.ltweb.backend.dto.response.BookingPageResponse;
import com.ltweb.backend.dto.response.BookingResponse;
import com.ltweb.backend.dto.response.RefundRequestResponse;
import com.ltweb.backend.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1")
@RequiredArgsConstructor
public class BookingController {

  private final BookingService bookingService;

  @PostMapping("/bookings")
  public ApiResponse<BookingResponse> createBooking(
      @RequestBody @Valid CreateBookingRequest request) {
    ApiResponse<BookingResponse> apiResponse = new ApiResponse<>();
    apiResponse.setMessage("Booking created successfully!");
    apiResponse.setResult(bookingService.createBooking(request));
    return apiResponse;
  }

  @PostMapping("/staff/bookings")
  @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
  public ApiResponse<BookingResponse> createStaffBooking(
      @RequestBody @Valid StaffBookingRequest request) {
    ApiResponse<BookingResponse> apiResponse = new ApiResponse<>();
    apiResponse.setMessage("Staff booking created successfully!");
    apiResponse.setResult(bookingService.createStaffBooking(request));
    return apiResponse;
  }

  /** Danh sách đơn quản lý theo trang; tham số xem {@link BookingSearchRequest}. */
  @GetMapping("/bookings")
  @PreAuthorize("hasAnyRole('ADMIN','STAFF','MANAGER')")
  public ApiResponse<BookingPageResponse> searchBookings(BookingSearchRequest request) {
    ApiResponse<BookingPageResponse> apiResponse = new ApiResponse<>();
    apiResponse.setResult(bookingService.searchBookings(request));
    return apiResponse;
  }

  @GetMapping("/refund-requests")
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
  public ApiResponse<List<RefundRequestResponse>> getRefundRequests() {
    ApiResponse<List<RefundRequestResponse>> apiResponse = new ApiResponse<>();
    apiResponse.setResult(bookingService.getRefundRequests());
    return apiResponse;
  }

  @GetMapping("/bookings/{id}")
  public ApiResponse<BookingResponse> getBookingById(@PathVariable("id") Long id) {
    ApiResponse<BookingResponse> apiResponse = new ApiResponse<>();
    apiResponse.setResult(bookingService.getBookingById(id));
    return apiResponse;
  }

  @GetMapping("/users/me/bookings")
  public ApiResponse<List<BookingResponse>> getMyBookings() {
    ApiResponse<List<BookingResponse>> apiResponse = new ApiResponse<>();
    apiResponse.setResult(bookingService.getMyBookings());
    return apiResponse;
  }

  @GetMapping("/users/me/bookings/{id}")
  public ApiResponse<BookingResponse> getMyBooking(@PathVariable("id") Long id) {
    ApiResponse<BookingResponse> apiResponse = new ApiResponse<>();
    apiResponse.setResult(bookingService.getMyBookingById(id));
    return apiResponse;
  }

  @PostMapping("/bookings/{id}/cancel")
  public ApiResponse<String> cancelBooking(@PathVariable("id") Long id) {
    bookingService.cancelBooking(id);
    ApiResponse<String> apiResponse = new ApiResponse<>();
    apiResponse.setMessage("Booking cancelled successfully!");
    return apiResponse;
  }

  @PutMapping("/bookings/{id}/promotion")
  public ApiResponse<BookingResponse> applyPromotion(
      @PathVariable Long id, @RequestBody @Valid ApplyPromotionRequest request) {
    return new ApiResponse<>(
        200, "Promotion applied!", bookingService.applyPromotion(id, request.promotionCode()));
  }

  @DeleteMapping("/bookings/{id}/promotion")
  public ApiResponse<BookingResponse> removePromotion(@PathVariable Long id) {
    return new ApiResponse<>(200, "Promotion removed!", bookingService.applyPromotion(id, null));
  }

  @PostMapping("/bookings/{id}/refund-requests")
  public ApiResponse<BookingResponse> requestRefund(
      @PathVariable("id") Long id, @RequestBody Map<String, String> body) {
    String reason = body.getOrDefault("reason", "");
    ApiResponse<BookingResponse> apiResponse = new ApiResponse<>();
    apiResponse.setResult(bookingService.requestRefund(id, reason));
    apiResponse.setMessage("Refund request submitted successfully!");
    return apiResponse;
  }

  @PostMapping("/bookings/{id}/refund-decision")
  @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
  public ApiResponse<BookingResponse> decideRefund(
      @PathVariable("id") Long id, @RequestBody @Valid RefundDecisionRequest request) {
    ApiResponse<BookingResponse> apiResponse = new ApiResponse<>();
    apiResponse.setResult(
        bookingService.processRefund(id, request.getApproved(), request.getNote()));
    apiResponse.setMessage(
        !request.getApproved()
            ? "Refund rejected!"
            : apiResponse.getResult().getStatus() == com.ltweb.backend.enums.BookingStatus.REFUNDED
                ? "Refund confirmed!"
                : "Refund is awaiting gateway confirmation.");
    return apiResponse;
  }
}
