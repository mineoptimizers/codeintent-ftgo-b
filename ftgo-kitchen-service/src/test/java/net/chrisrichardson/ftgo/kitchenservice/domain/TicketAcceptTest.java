package net.chrisrichardson.ftgo.kitchenservice.domain;

import net.chrisrichardson.ftgo.common.UnsupportedStateTransitionException;
import net.chrisrichardson.ftgo.kitchenservice.api.TicketDetails;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class TicketAcceptTest {

  private Ticket ticket;

  @Before
  public void setUp() {
    ticket = new Ticket(1L, 2L, new TicketDetails(Collections.emptyList()));
    ticket.confirmCreate();
  }

  @Test
  public void shouldMoveToAcceptedAndAllowPreparing() {
    assertEquals(1, ticket.accept(LocalDateTime.now().plusHours(1)).size());
    // preparing() is only valid from ACCEPTED
    assertEquals(1, ticket.preparing().size());
  }

  @Test(expected = UnsupportedStateTransitionException.class)
  public void shouldNotAcceptTwice() {
    ticket.accept(LocalDateTime.now().plusHours(1));
    ticket.accept(LocalDateTime.now().plusHours(1));
  }

  @Test(expected = IllegalArgumentException.class)
  public void shouldRejectReadyByInThePast() {
    ticket.accept(LocalDateTime.now().minusMinutes(1));
  }

  @Test(expected = UnsupportedStateTransitionException.class)
  public void shouldNotPrepareBeforeAcceptance() {
    ticket.preparing();
  }
}
