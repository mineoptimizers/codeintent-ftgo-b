package net.chrisrichardson.ftgo.kitchenservice.domain;

import net.chrisrichardson.ftgo.common.Money;
import org.junit.Test;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RestaurantTest {

  private static final MenuItem SAMOSA = new MenuItem("1", "Samosa", new Money("3.00"));
  private static final MenuItem NAAN = new MenuItem("2", "Naan", new Money("2.50"));

  @Test
  public void shouldReplaceMenuItemsWhenMenuRevised() {
    Restaurant restaurant = new Restaurant(1L, Collections.singletonList(SAMOSA));

    assertTrue(restaurant.reviseMenu(new RestaurantMenu(Collections.singletonList(NAAN))).isEmpty());

    assertEquals(Collections.singletonList(NAAN), restaurant.getMenuItems());
  }
}
