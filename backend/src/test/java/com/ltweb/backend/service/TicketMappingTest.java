package com.ltweb.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ltweb.backend.entity.Seat;
import com.ltweb.backend.entity.Ticket;
import com.ltweb.backend.enums.SeatType;
import com.ltweb.backend.mapper.TicketMapper;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class TicketMappingTest {
  private final TicketMapper mapper = Mappers.getMapper(TicketMapper.class);

  @Test
  void seatMapCarriesTheSeatTypeSoVipAndCoupleSeatsCanBeShown() {
    Seat seat = Seat.builder().id(4L).seatCode("H7").seatType(SeatType.COUPLE).build();
    Ticket ticket = Ticket.builder().id(10L).seat(seat).build();

    assertThat(mapper.toTicketResponse(ticket).getSeatType()).isEqualTo(SeatType.COUPLE);
  }
}
