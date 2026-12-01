package net.chrisrichardson.ftgo.orderservice.api.events;

import org.apache.commons.lang.builder.EqualsBuilder;
import org.apache.commons.lang.builder.HashCodeBuilder;
import org.apache.commons.lang.builder.ToStringBuilder;

/**
 * Published when the create-order saga rejects an order. Since OrderCreatedEvent is only published on approval, this
 * event carries the order's details so that subscribers that record every order (e.g. order history) can still do so.
 * Older publishers sent it without details.
 */
public class OrderRejected implements OrderDomainEvent {

  private OrderDetails orderDetails;
  private String restaurantName;

  public OrderRejected() {
  }

  public OrderRejected(OrderDetails orderDetails, String restaurantName) {
    this.orderDetails = orderDetails;
    this.restaurantName = restaurantName;
  }

  public OrderDetails getOrderDetails() {
    return orderDetails;
  }

  public void setOrderDetails(OrderDetails orderDetails) {
    this.orderDetails = orderDetails;
  }

  public String getRestaurantName() {
    return restaurantName;
  }

  public void setRestaurantName(String restaurantName) {
    this.restaurantName = restaurantName;
  }

  @Override
  public String toString() {
    return ToStringBuilder.reflectionToString(this);
  }

  @Override
  public boolean equals(Object o) {
    return EqualsBuilder.reflectionEquals(this, o);
  }

  @Override
  public int hashCode() {
    return HashCodeBuilder.reflectionHashCode(this);
  }
}
