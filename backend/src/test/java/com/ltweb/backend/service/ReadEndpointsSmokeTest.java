package com.ltweb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ltweb.backend.entity.Booking;
import com.ltweb.backend.entity.BookingFood;
import com.ltweb.backend.entity.Food;
import com.ltweb.backend.entity.Payment;
import com.ltweb.backend.entity.Showtime;
import com.ltweb.backend.entity.Ticket;
import com.ltweb.backend.entity.User;
import com.ltweb.backend.enums.BookingStatus;
import com.ltweb.backend.enums.PaymentMethod;
import com.ltweb.backend.enums.PaymentStatus;
import com.ltweb.backend.enums.TicketStatus;
import com.ltweb.backend.repository.BookingRepository;
import com.ltweb.backend.repository.FoodRepository;
import com.ltweb.backend.repository.ShowtimeRepository;
import com.ltweb.backend.repository.TicketRepository;
import com.ltweb.backend.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.http.MediaType;
import org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Gọi mọi API đọc dữ liệu với từng vai trò trên ứng dụng đầy đủ (H2, Open Session in View tắt như
 * cấu hình chạy thật). Mục tiêu là bắt lỗi chỉ lộ ra lúc chạy, như LazyInitializationException khi
 * mapper đọc quan hệ lazy ngoài transaction. Không kiểm tra nội dung phản hồi; mã 4xx do phân quyền
 * là hợp lệ, chỉ 5xx bị coi là lỗi.
 */
@SpringBootTest(
    properties = {
      "spring.datasource.url=jdbc:h2:mem:read_smoke;MODE=MySQL;DB_CLOSE_DELAY=-1",
      "spring.datasource.driver-class-name=org.h2.Driver",
      "spring.datasource.username=sa",
      "spring.datasource.password=",
      "spring.datasource.hikari.connection-init-sql=SELECT 1",
      "spring.flyway.enabled=false",
      "spring.jpa.hibernate.ddl-auto=create-drop",
      "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
      "spring.jpa.show-sql=false",
      "spring.mail.username=test@example.com",
      "spring.mail.password=unused",
      "jwt.secret-key=smoke-test-secret-key-smoke-test-secret-key-smoke-test-secret-key-0123",
      "vnpay.tmn-code=TEST",
      "vnpay.secret-key=smoke-test-secret"
    })
@AutoConfigureMockMvc
class ReadEndpointsSmokeTest {
  private static final List<String> ROLES = List.of("ADMIN", "MANAGER", "STAFF", "USER");

  @Autowired MockMvc mvc;
  @Autowired ApplicationContext context;
  @Autowired DataSeedService seeder;
  @Autowired TransactionTemplate tx;
  @Autowired Clock clock;
  @Autowired UserRepository users;
  @Autowired ShowtimeRepository showtimes;
  @Autowired TicketRepository tickets;
  @Autowired BookingRepository bookings;
  @Autowired FoodRepository foods;

  @MockitoBean StringRedisTemplate redis;

  // Bean riêng của RedisConfig dùng để giữ/nhả ghế (cùng kiểu cha với StringRedisTemplate nên chọn
  // theo tên). Dùng spy vì repository Redis cũ cần connection factory thật lúc khởi động.
  @MockitoSpyBean(name = "redisTemplate")
  RedisTemplate<String, String> seatHolds;

  // Một ApplicationContext (và một database H2) cho cả lớp: chỉ nạp dữ liệu một lần.
  private static Ids ids;

  @BeforeEach
  void seed() {
    @SuppressWarnings("unchecked")
    ValueOperations<String, String> values = mock(ValueOperations.class);
    when(redis.opsForValue()).thenReturn(values);
    when(values.multiGet(anyCollection()))
        .thenAnswer(call -> Arrays.asList(new String[call.<Collection<?>>getArgument(0).size()]));
    // Script Lua nhả khóa ghế: coi như đã nhả, không cần Redis thật.
    doReturn(1L).when(seatHolds).execute(any(RedisScript.class), anyList(), any());
    if (ids == null) {
      ids = tx.execute(status -> seedData());
    }
  }

  @Test
  void everyReadEndpointAnswersWithoutServerErrorsForEveryRole() throws Exception {
    List<String> failures = new ArrayList<>();
    for (String path : paths()) {
      for (String role : ROLES) {
        MvcResult result = mvc.perform(get(path).with(as(role))).andReturn();
        if (result.getResponse().getStatus() >= 500) {
          failures.add(describe(role, "GET " + path, result));
        }
      }
      MvcResult anonymous = mvc.perform(get(path)).andReturn();
      if (anonymous.getResponse().getStatus() >= 500) {
        failures.add(describe("anonymous", "GET " + path, anonymous));
      }
    }
    assertThat(failures).isEmpty();
  }

  @Test
  void openSessionInViewIsOffSoLazyLoadingOutsideServicesWouldFail() {
    assertThat(context.getBeanNamesForType(OpenEntityManagerInViewInterceptor.class)).isEmpty();
  }

  @Test
  void authenticatedRolesReachTheirOwnScreens() throws Exception {
    // Đảm bảo bài kiểm tra trên thật sự đi vào service, không dừng ở 401/403.
    assertOk("ADMIN", "/v1/bookings?q=BK&status=COMPLETED&from=2026-01-01&page=1&size=5");
    assertOk("ADMIN", "/v1/admin/analytics/dashboard");
    assertOk("MANAGER", "/v1/admin/reports/revenue");
    assertOk("STAFF", "/v1/staff/dashboard");
    assertOk("STAFF", "/v1/bookings/" + ids.bookingId());
    assertOk("USER", "/v1/users/me/bookings");
  }

  @Test
  void nestedPublicRoutesDoNotExposeRoomOrPersonalData() throws Exception {
    for (String path : List.of(
        "/v1/movies/" + ids.movieId() + "/showtimes",
        "/v1/branches/" + ids.branchId() + "/schedule",
        "/v1/showtimes/" + ids.showtimeId() + "/seat-map")) {
      mvc.perform(get(path)).andExpect(status().isOk());
    }
    for (String path : List.of(
        "/v1/rooms/" + ids.roomId() + "/seats",
        "/v1/movies/" + ids.movieId() + "/ratings/me",
        "/v1/users/me/bookings", "/v1/admin/foods", "/v1/refund-requests", "/v1/showtimes/today")) {
      mvc.perform(get(path)).andExpect(status().isUnauthorized());
    }
    mvc.perform(get("/v1/refund-requests").with(as("STAFF"))).andExpect(status().isForbidden());
    mvc.perform(get("/v1/refund-requests").with(as("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.result[0].bookingId").exists())
        .andExpect(jsonPath("$.result[0].tickets").doesNotExist());
  }

  @Test
  void bookingPageUsesOneBasedDataAndKeepsSummary() throws Exception {
    mvc.perform(get("/v1/bookings").with(as("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.result.page").value(1))
        .andExpect(jsonPath("$.result.data").isArray())
        .andExpect(jsonPath("$.result.summary").isMap())
        .andExpect(jsonPath("$.result.content").doesNotExist());
  }

  @Test
  void refundDecisionRequiresExplicitApprovalAndPromotionRequiresCode() throws Exception {
    mvc.perform(post("/v1/bookings/" + ids.counterBookingId() + "/refund-decision")
            .with(as("ADMIN")).contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest());
    mvc.perform(put("/v1/bookings/" + ids.bookingId() + "/promotion")
            .with(as("USER")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"promotionCode\":\"  \"}"))
        .andExpect(status().isBadRequest());
  }

  @Test
  void updatingACheckedInTicketMapsItsCheckerInsideTheTransaction() throws Exception {
    // Vé đầu tiên đã được soát: phản hồi đọc checkedInBy (lazy) nên phải map trong transaction.
    MvcResult result =
        mvc.perform(
                put("/v1/tickets/" + ids.ticketId())
                    .with(as("ADMIN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"qrCode\":\"BK-SMOKE-UPDATED\"}"))
            .andReturn();
    assertThat(result.getResponse().getStatus())
        .as(describe("ADMIN", "PUT /v1/tickets/" + ids.ticketId(), result))
        .isEqualTo(200);
  }

  @Test
  void staffCheckInLoadsTicketsSeatsAndShowtimeInsideTheTransaction() throws Exception {
    assertWriteOk(
        "STAFF",
        post("/v1/tickets/check-in")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"code\":\"BK-SMOKE-ONLINE\"}"),
        "POST /v1/tickets/check-in");
  }

  @Test
  void approvingACashRefundReleasesSeatsAndReturnsTheRefundedBooking() throws Exception {
    MvcResult result =
        assertWriteOk(
            "ADMIN",
            post("/v1/bookings/" + ids.counterBookingId() + "/refund-decision")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"approved\":true,\"note\":\"Hoan tai quay\"}"),
            "POST /v1/bookings/{id}/refund-decision");
    assertThat(result.getResponse().getContentAsString()).contains("\"REFUNDED\"");
  }

  private MvcResult assertWriteOk(
      String role,
      org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request,
      String label)
      throws Exception {
    MvcResult result = mvc.perform(request.with(as(role))).andReturn();
    assertThat(result.getResponse().getStatus())
        .as(describe(role, label, result) + " " + result.getResponse().getContentAsString())
        .isEqualTo(200);
    return result;
  }

  private void assertOk(String role, String path) throws Exception {
    MvcResult result = mvc.perform(get(path).with(as(role))).andReturn();
    assertThat(result.getResponse().getStatus())
        .as(describe(role, "GET " + path, result))
        .isEqualTo(200);
  }

  private List<String> paths() {
    LocalDate today = LocalDate.now(clock);
    return List.of(
        "/v1/admin/analytics/dashboard",
        "/v1/admin/audit-logs",
        "/v1/admin/reports/operations",
        "/v1/admin/reports/revenue",
        "/v1/admin/reports/revenue.xlsx",
        "/v1/admin/reports/operations.xlsx",
        "/v1/admin/settings",
        "/v1/bookings",
        "/v1/bookings?q=BK&paymentStatus=PAID&showtimeDate=" + today + "&checkedInDate=" + today,
        "/v1/refund-requests",
        "/v1/bookings/" + ids.bookingId(),
        "/v1/users/me/bookings",
        "/v1/users/me/bookings/" + ids.bookingId(),
        "/v1/branches",
        "/v1/branches/" + ids.branchId(),
        "/v1/directors",
        "/v1/directors/" + ids.directorId(),
        "/v1/foods",
        "/v1/admin/foods",
        "/v1/foods/" + ids.foodId(),
        "/v1/genres",
        "/v1/genres/" + ids.genreId(),
        "/v1/movies",
        "/v1/movies/catalog",
        "/v1/movies/catalog?sort=RATING&status=NOW_SHOWING&genreId="
            + ids.genreId()
            + "&ageRating=T13&movieName=a%25&page=2&size=500",
        "/v1/movies/catalog?status=FOO",
        "/v1/movies?status=UPCOMING",
        "/v1/movies?status=NOW_SHOWING",
        "/v1/movies/" + ids.movieId(),
        "/v1/movies/" + ids.movieId() + "/ratings/me",
        "/v1/movies/" + ids.movieId() + "/ratings",
        "/v1/movies/" + ids.movieId() + "/ratings?page=3&size=0",
        "/v1/notifications",
        "/v1/notifications/unread-count",
        "/v1/promotions",
        "/v1/promotions/available",
        "/v1/rooms",
        "/v1/rooms/" + ids.roomId(),
        "/v1/seats/" + ids.seatId(),
        "/v1/rooms/" + ids.roomId() + "/seats",
        "/v1/showtimes",
        "/v1/showtimes/today",
        "/v1/showtimes/" + ids.showtimeId(),
        "/v1/rooms/" + ids.roomId() + "/showtimes",
        "/v1/movies/" + ids.movieId() + "/showtimes",
        "/v1/branches/" + ids.branchId() + "/schedule",
        "/v1/staff/dashboard",
        "/v1/staff/customers/lookup?phone=0902000001",
        "/v1/tickets",
        "/v1/showtimes/" + ids.showtimeId() + "/seat-map",
        "/v1/tickets/" + ids.ticketId(),
        "/v1/users",
        "/v1/users/" + ids.userId(),
        "/v1/users/me");
  }

  private Ids seedData() {
    seeder.seedInitialData();
    Showtime showtime =
        showtimes.findAll().stream()
            .filter(s -> s.getStartTime().isAfter(LocalDateTime.now(clock)))
            .findFirst()
            .orElseThrow();
    // Đưa suất vào khung soát vé (mở 60 phút trước giờ chiếu).
    LocalDateTime start = LocalDateTime.now(clock).plusMinutes(30);
    showtime.setStartTime(start);
    showtime.setEndTime(start.plusHours(2));
    Long branchId = showtime.getRoom().getBranch().getBranchId();
    for (String name : List.of("manager", "staff")) {
      User operator = users.findByUsername(name).orElseThrow();
      operator.setBranchId(branchId);
    }
    User customer = users.findByUsername("user").orElseThrow();
    User staff = users.findByUsername("staff").orElseThrow();
    Food food = foods.findAll().getFirst();

    List<Ticket> free = tickets.findByShowtimeIdForUpdate(showtime.getId());
    Booking online = paidBooking("BK-SMOKE-ONLINE", showtime, customer, null, free.subList(0, 2));
    online.getBookingFoods().add(food(online, food));
    online.getTickets().getFirst().setCheckedInAt(LocalDateTime.now(clock));
    online.getTickets().getFirst().setCheckedInBy(staff);
    Booking counter = paidBooking("BK-SMOKE-COUNTER", showtime, null, staff, free.subList(2, 3));
    counter.setStatus(BookingStatus.REFUND_REQUESTED);
    counter.getPayment().setRefundReason("Khach doi y");
    bookings.save(online);
    bookings.save(counter);

    return new Ids(
        online.getId(),
        counter.getId(),
        branchId,
        showtime.getMovie().getDirector() == null ? 1L : showtime.getMovie().getDirector().getId(),
        food.getId(),
        showtime.getMovie().getGenres().stream().findFirst().map(g -> g.getId()).orElse(1L),
        showtime.getMovie().getId(),
        showtime.getRoom().getId(),
        free.getFirst().getSeat().getId(),
        showtime.getId(),
        free.getFirst().getId(),
        customer.getId());
  }

  private Booking paidBooking(
      String code, Showtime showtime, User customer, User staff, List<Ticket> seats) {
    BigDecimal total =
        seats.stream().map(Ticket::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);
    Booking booking =
        Booking.builder()
            .bookingCode(code)
            .user(customer)
            .staffUser(staff)
            .showtime(showtime)
            .status(BookingStatus.COMPLETED)
            .totalAmount(total)
            .build();
    Payment payment = new Payment();
    payment.setPaymentStatus(PaymentStatus.PAID);
    payment.setPaymentMethod(staff == null ? PaymentMethod.VNPAY : PaymentMethod.CASH);
    payment.setPaidAt(LocalDateTime.now(clock).minusHours(1));
    booking.setPayment(payment);
    for (Ticket ticket : seats) {
      ticket.setBooking(booking);
      ticket.setTicketStatus(TicketStatus.BOOKED);
      ticket.setQrCode(code + "-" + ticket.getId());
      booking.getTickets().add(ticket);
    }
    return booking;
  }

  private static BookingFood food(Booking booking, Food food) {
    return BookingFood.builder()
        .booking(booking)
        .food(food)
        .quantity(2)
        .unitPrice(food.getPrice())
        .subtotal(food.getPrice().multiply(BigDecimal.TWO))
        .build();
  }

  /** Đăng nhập sẵn cho request qua repository mặc định của Spring Security (không cần JWT). */
  private static RequestPostProcessor as(String role) {
    return request -> {
      var context = SecurityContextHolder.createEmptyContext();
      context.setAuthentication(
          UsernamePasswordAuthenticationToken.authenticated(
              username(role), null, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
      request.setAttribute(
          RequestAttributeSecurityContextRepository.DEFAULT_REQUEST_ATTR_NAME, context);
      return request;
    };
  }

  private static String username(String role) {
    return role.equals("USER") ? "user" : role.toLowerCase();
  }

  private static String describe(String role, String request, MvcResult result) {
    Exception error = result.getResolvedException();
    Throwable root = error;
    while (root != null && root.getCause() != null) {
      root = root.getCause();
    }
    return role
        + " "
        + request
        + " -> "
        + result.getResponse().getStatus()
        + (root == null ? "" : " " + root.getClass().getSimpleName() + ": " + root.getMessage());
  }

  private record Ids(
      Long bookingId,
      Long counterBookingId,
      Long branchId,
      Long directorId,
      Long foodId,
      Long genreId,
      Long movieId,
      Long roomId,
      Long seatId,
      Long showtimeId,
      Long ticketId,
      Long userId) {}
}
