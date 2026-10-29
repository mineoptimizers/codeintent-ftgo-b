package net.chrisrichardson.ftgo.kitchenservice.domain;

import net.chrisrichardson.ftgo.common.Money;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.Optional;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class KitchenServiceTest {

  private static final MenuItem SAMOSA = new MenuItem("1", "Samosa", new Money("3.00"));
  private static final MenuItem NAAN = new MenuItem("2", "Naan", new Money("2.50"));

  private RestaurantRepository restaurantRepository;
  private KitchenService kitchenService;

  @Before
  public void setUp() {
    restaurantRepository = mock(RestaurantRepository.class);
    kitchenService = new KitchenService();
    ReflectionTestUtils.setField(kitchenService, "restaurantRepository", restaurantRepository);
  }

  @Test
  public void shouldReviseMenu() {
    Restaurant restaurant = new Restaurant(1L, Collections.singletonList(SAMOSA));
    when(restaurantRepository.findById(1L)).thenReturn(Optional.of(restaurant));

    kitchenService.reviseMenu(1L, new RestaurantMenu(Collections.singletonList(NAAN)));

    assertEquals(Collections.singletonList(NAAN), restaurant.getMenuItems());
    verify(restaurantRepository).save(restaurant);
  }

  @Test
  public void shouldFailToReviseMenuOfUnknownRestaurant() {
    when(restaurantRepository.findById(2L)).thenReturn(Optional.empty());

    try {
      kitchenService.reviseMenu(2L, new RestaurantMenu(Collections.singletonList(NAAN)));
      throw new AssertionError("expected RestaurantNotFoundException");
    } catch (RestaurantNotFoundException e) {
      // expected
    }

    verify(restaurantRepository, never()).save(org.mockito.ArgumentMatchers.any(Restaurant.class));
  }
}
