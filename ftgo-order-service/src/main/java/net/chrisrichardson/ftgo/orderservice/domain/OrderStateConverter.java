package net.chrisrichardson.ftgo.orderservice.domain;

import net.chrisrichardson.ftgo.orderservice.api.events.OrderState;

import javax.persistence.AttributeConverter;
import javax.persistence.Converter;

/**
 * Stores OrderState by its established column value. CANCELLATION_PENDING was renamed from CANCEL_PENDING in code
 * only; existing rows hold CANCEL_PENDING, so that stays the stored value.
 */
@Converter
public class OrderStateConverter implements AttributeConverter<OrderState, String> {

  static final String CANCELLATION_PENDING_COLUMN_VALUE = "CANCEL_PENDING";

  @Override
  public String convertToDatabaseColumn(OrderState state) {
    if (state == null)
      return null;
    return state == OrderState.CANCELLATION_PENDING ? CANCELLATION_PENDING_COLUMN_VALUE : state.name();
  }

  @Override
  public OrderState convertToEntityAttribute(String value) {
    if (value == null)
      return null;
    return CANCELLATION_PENDING_COLUMN_VALUE.equals(value) ? OrderState.CANCELLATION_PENDING : OrderState.valueOf(value);
  }
}
