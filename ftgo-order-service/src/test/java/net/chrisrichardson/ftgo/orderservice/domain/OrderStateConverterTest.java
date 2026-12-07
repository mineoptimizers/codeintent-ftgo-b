package net.chrisrichardson.ftgo.orderservice.domain;

import com.fasterxml.jackson.databind.ObjectMapper;
import net.chrisrichardson.ftgo.orderservice.api.events.OrderState;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class OrderStateConverterTest {

  private final OrderStateConverter converter = new OrderStateConverter();

  @Test
  public void shouldKeepStoredValueOfCancellationPending() {
    assertEquals("CANCEL_PENDING", converter.convertToDatabaseColumn(OrderState.CANCELLATION_PENDING));
    assertEquals(OrderState.CANCELLATION_PENDING, converter.convertToEntityAttribute("CANCEL_PENDING"));
  }

  @Test
  public void shouldRoundTripEveryState() {
    for (OrderState state : OrderState.values())
      assertEquals(state, converter.convertToEntityAttribute(converter.convertToDatabaseColumn(state)));
  }

  @Test
  public void shouldKeepPublishedNameOfCancellationPending() throws Exception {
    ObjectMapper objectMapper = new ObjectMapper();
    assertEquals("\"CANCEL_PENDING\"", objectMapper.writeValueAsString(OrderState.CANCELLATION_PENDING));
    assertEquals(OrderState.CANCELLATION_PENDING, objectMapper.readValue("\"CANCEL_PENDING\"", OrderState.class));
  }
}
