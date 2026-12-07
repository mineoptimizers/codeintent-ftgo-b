package net.chrisrichardson.ftgo.restaurantservice.web;

import io.eventuate.common.json.mapper.JSonMapper;
import net.chrisrichardson.ftgo.common.CommonJsonMapperInitializer;
import net.chrisrichardson.ftgo.common.Money;
import net.chrisrichardson.ftgo.restaurantservice.domain.MenuItem;
import net.chrisrichardson.ftgo.restaurantservice.domain.Restaurant;
import net.chrisrichardson.ftgo.restaurantservice.domain.RestaurantMenu;
import net.chrisrichardson.ftgo.restaurantservice.domain.RestaurantService;
import org.junit.Before;
import org.junit.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;
import java.util.Optional;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class RestaurantControllerTest {

  private static final long RESTAURANT_ID = 1L;
  private static final String RESTAURANT_NAME = "Ajanta";
  private static final String CHICKEN_VINDALOO_MENU_ITEM_ID = "1";
  private static final String CHICKEN_VINDALOO = "Chicken Vindaloo";
  private static final Money CHICKEN_VINDALOO_PRICE = new Money("12.34");

  private RestaurantService restaurantService;
  private MockMvc mockMvc;

  @Before
  public void setUp() {
    restaurantService = mock(RestaurantService.class);
    CommonJsonMapperInitializer.registerMoneyModule();
    MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter(JSonMapper.objectMapper);
    mockMvc = MockMvcBuilders.standaloneSetup(new RestaurantController(restaurantService))
            .setMessageConverters(converter)
            .build();
  }

  @Test
  public void shouldGetRestaurantWithMenu() throws Exception {
    RestaurantMenu menu = new RestaurantMenu(Collections.singletonList(
            new MenuItem(CHICKEN_VINDALOO_MENU_ITEM_ID, CHICKEN_VINDALOO, CHICKEN_VINDALOO_PRICE)));
    Restaurant restaurant = new Restaurant(RESTAURANT_NAME, menu);
    restaurant.setId(RESTAURANT_ID);

    when(restaurantService.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));

    mockMvc.perform(get("/restaurants/" + RESTAURANT_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", equalTo((int) RESTAURANT_ID)))
            .andExpect(jsonPath("$.name", equalTo(RESTAURANT_NAME)))
            .andExpect(jsonPath("$.menu.menuItems", hasSize(1)))
            .andExpect(jsonPath("$.menu.menuItems[0].id", equalTo(CHICKEN_VINDALOO_MENU_ITEM_ID)))
            .andExpect(jsonPath("$.menu.menuItems[0].name", equalTo(CHICKEN_VINDALOO)))
            .andExpect(jsonPath("$.menu.menuItems[0].price", equalTo(CHICKEN_VINDALOO_PRICE.asString())));
  }

  @Test
  public void shouldReturnNotFoundForUnknownRestaurant() throws Exception {
    when(restaurantService.findById(RESTAURANT_ID)).thenReturn(Optional.empty());

    mockMvc.perform(get("/restaurants/" + RESTAURANT_ID))
            .andExpect(status().isNotFound());
  }
}
