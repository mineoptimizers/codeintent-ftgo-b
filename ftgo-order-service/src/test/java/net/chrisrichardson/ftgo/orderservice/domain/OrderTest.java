package net.chrisrichardson.ftgo.orderservice.domain;

import io.eventuate.tram.events.aggregates.ResultWithDomainEvents;
import net.chrisrichardson.ftgo.common.Money;
import net.chrisrichardson.ftgo.common.RevisedOrderLineItem;
import net.chrisrichardson.ftgo.orderservice.OrderDetailsMother;
import net.chrisrichardson.ftgo.orderservice.RestaurantMother;
import net.chrisrichardson.ftgo.orderservice.api.events.OrderAuthorized;
import net.chrisrichardson.ftgo.orderservice.api.events.OrderCreatedEvent;
import net.chrisrichardson.ftgo.orderservice.api.events.OrderDomainEvent;
import net.chrisrichardson.ftgo.orderservice.api.events.OrderLineItem;
import net.chrisrichardson.ftgo.orderservice.api.events.OrderState;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static java.util.Collections.singletonList;
import static net.chrisrichardson.ftgo.orderservice.OrderDetailsMother.*;
import static net.chrisrichardson.ftgo.orderservice.RestaurantMother.AJANTA_ID;
import static net.chrisrichardson.ftgo.orderservice.RestaurantMother.AJANTA_RESTAURANT;
import static net.chrisrichardson.ftgo.orderservice.RestaurantMother.CHICKEN_VINDALOO_MENU_ITEM_ID;
import static net.chrisrichardson.ftgo.orderservice.RestaurantMother.CHICKEN_VINDALOO_PRICE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

public class OrderTest {

  private ResultWithDomainEvents<Order, OrderDomainEvent> createResult;
  private Order order;

  @Before
  public void setUp() throws Exception {
    createResult = Order.createOrder(CONSUMER_ID, AJANTA_RESTAURANT, OrderDetailsMother.DELIVERY_INFORMATION, chickenVindalooLineItems());
    order = createResult.result;
  }

  @Test
  public void shouldCreateOrder() {
    assertEquals(singletonList(new OrderCreatedEvent(CHICKEN_VINDALOO_ORDER_DETAILS, OrderDetailsMother.DELIVERY_ADDRESS, RestaurantMother.AJANTA_RESTAURANT_NAME)), createResult.events);

    assertEquals(OrderState.APPROVAL_PENDING, order.getState());
    // ...
  }

  @Test
  public void shouldCalculateTotal() {
    assertEquals(CHICKEN_VINDALOO_PRICE.multiply(CHICKEN_VINDALOO_QUANTITY), order.getOrderTotal());
  }

  @Test
  public void shouldAuthorize() {
    List<OrderDomainEvent> events = order.noteApproved();
    assertEquals(singletonList(new OrderAuthorized()), events);
    assertEquals(OrderState.APPROVED, order.getState());
  }

  @Test
  public void shouldReviseOrder() {

    order.noteApproved();

    OrderRevision orderRevision = new OrderRevision(Optional.empty(), Collections.singletonList(new RevisedOrderLineItem(10, "1")));

    ResultWithDomainEvents<LineItemQuantityChange, OrderDomainEvent> result = order.revise(orderRevision);

    assertEquals(CHICKEN_VINDALOO_PRICE.multiply(10), result.result.getNewOrderTotal());

    order.confirmRevision(orderRevision);

    assertEquals(CHICKEN_VINDALOO_PRICE.multiply(10), order.getOrderTotal());
  }

  private static final String SAMOSA_MENU_ITEM_ID = "2";
  private static final Money SAMOSA_PRICE = new Money("3.50");
  private static final int SAMOSA_QUANTITY = 4;

  private Order makeApprovedChickenVindalooAndSamosaOrder() {
    List<OrderLineItem> lineItems = new ArrayList<>(chickenVindalooLineItems());
    lineItems.add(new OrderLineItem(SAMOSA_MENU_ITEM_ID, "Samosa", SAMOSA_PRICE, SAMOSA_QUANTITY));
    Order order = new Order(CONSUMER_ID, AJANTA_ID, OrderDetailsMother.DELIVERY_INFORMATION, lineItems);
    order.noteApproved();
    return order;
  }

  @Test
  public void shouldReviseOnlySomeLineItemsOfOrder() {
    Order order = makeApprovedChickenVindalooAndSamosaOrder();

    OrderRevision orderRevision = new OrderRevision(Optional.empty(),
            singletonList(new RevisedOrderLineItem(2, CHICKEN_VINDALOO_MENU_ITEM_ID)));

    ResultWithDomainEvents<LineItemQuantityChange, OrderDomainEvent> result = order.revise(orderRevision);

    Money expectedTotal = CHICKEN_VINDALOO_PRICE.multiply(2).add(SAMOSA_PRICE.multiply(SAMOSA_QUANTITY));
    assertEquals(expectedTotal, result.result.getNewOrderTotal());

    order.confirmRevision(orderRevision);

    assertEquals(OrderState.APPROVED, order.getState());
    assertEquals(expectedTotal, order.getOrderTotal());
    assertEquals(2, findLineItem(order, CHICKEN_VINDALOO_MENU_ITEM_ID).getQuantity());
    assertEquals(SAMOSA_QUANTITY, findLineItem(order, SAMOSA_MENU_ITEM_ID).getQuantity());
  }

  @Test
  public void shouldRejectRevisionOfMenuItemNotInOrder() {
    Order order = makeApprovedChickenVindalooAndSamosaOrder();

    OrderRevision orderRevision = new OrderRevision(Optional.empty(),
            singletonList(new RevisedOrderLineItem(1, "no-such-menu-item")));

    try {
      order.revise(orderRevision);
      fail("expected InvalidMenuItemIdException");
    } catch (InvalidMenuItemIdException e) {
      // expected
    }

    assertEquals(OrderState.APPROVED, order.getState());
    assertEquals(CHICKEN_VINDALOO_QUANTITY, findLineItem(order, CHICKEN_VINDALOO_MENU_ITEM_ID).getQuantity());
    assertEquals(SAMOSA_QUANTITY, findLineItem(order, SAMOSA_MENU_ITEM_ID).getQuantity());
  }

  private OrderLineItem findLineItem(Order order, String menuItemId) {
    return order.getLineItems().stream()
            .filter(li -> li.getMenuItemId().equals(menuItemId))
            .findFirst()
            .get();
  }
}