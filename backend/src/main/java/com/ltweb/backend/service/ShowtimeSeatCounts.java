package com.ltweb.backend.service;

import com.ltweb.backend.entity.Showtime;
import com.ltweb.backend.repository.TicketRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Đếm theo trạng thái vé trong DB. Suất chưa có vé không có dòng GROUP BY. */
record ShowtimeSeatCounts(int total, int available) {
  static final ShowtimeSeatCounts EMPTY = new ShowtimeSeatCounts(0, 0);

  static Map<Long, ShowtimeSeatCounts> load(TicketRepository tickets, List<Showtime> showtimes) {
    if (showtimes.isEmpty()) return Map.of();

    List<Long> ids = showtimes.stream().map(Showtime::getId).toList();
    Map<Long, ShowtimeSeatCounts> counts = new HashMap<>();
    for (var row : tickets.countSeatsByShowtimeIds(ids)) {
      counts.put(
          row.getShowtimeId(),
          new ShowtimeSeatCounts(Math.toIntExact(row.getTotal()), Math.toIntExact(row.getAvailable())));
    }
    return counts;
  }
}
