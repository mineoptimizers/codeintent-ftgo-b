package net.chrisrichardson.ftgo.orderservice.web;

import io.eventuate.common.json.mapper.JSonMapper;
import net.chrisrichardson.ftgo.common.CommonJsonMapperInitializer;
import net.chrisrichardson.ftgo.orderservice.OrderDetailsMother;
import net.chrisrichardson.ftgo.orderservice.domain.InvalidMenuItemIdException;
import net.chrisrichardson.ftgo.orderservice.domain.OrderRepository;
import net.chrisrichardson.ftgo.orderservice.domain.OrderService;
import net.chrisrichardson.ftgo.orderservice.domain.RestaurantNotFoundException;
import org.junit.Before;
import org.junit.Test;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.web.servlet.setup.StandaloneMockMvcBuilder;

import java.util.Optional;

import static io.restassured.module.mockmvc.RestAssuredMockMvc.given;
import static net.chrisrichardson.ftgo.orderservice.OrderDetailsMother.CHICKEN_VINDALOO_ORDER;
import static net.chrisrichardson.ftgo.orderservice.OrderDetailsMother.CHICKEN_VINDALOO_ORDER_TOTAL;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class OrderControllerTest {

  private OrderService orderService;
  private OrderRepository orderRepository;
  private OrderController orderController;

  @Before
  public void setUp() {
    orderService = mock(OrderService.class);
    orderRepository = mock(OrderRepository.class);
    orderController = new OrderController(orderService, orderRepository);
  }


  @Test
  public void shouldFindOrder() {

    when(orderRepository.findById(1L)).thenReturn(Optional.of(CHICKEN_VINDALOO_ORDER));

    given().
            standaloneSetup(configureControllers(orderController)).
    when().
            get("/orders/1").
    then().
            statusCode(200).
            body("orderId", equalTo(new Long(OrderDetailsMother.ORDER_ID).intValue())).
            body("state", equalTo(OrderDetailsMother.CHICKEN_VINDALOO_ORDER_STATE.name())).
            body("orderTotal", equalTo(CHICKEN_VINDALOO_ORDER_TOTAL.asString()))
    ;
  }

  @Test
  public void shouldFindNotOrder() {
    when(orderRepository.findById(1L)).thenReturn(Optional.empty());

    given().
            standaloneSetup(configureControllers(new OrderController(orderService, orderRepository))).
    when().
            get("/orders/1").
    then().
            statusCode(404)
    ;
  }

  private static final String CREATE_ORDER_BODY =
          "{\"consumerId\":1,\"restaurantId\":2,\"lineItems\":[{\"menuItemId\":\"1\",\"quantity\":2}]}";

  @Test
  public void shouldCreateOrder() {
    when(orderService.createOrder(anyLong(), anyLong(), any(), anyList())).thenReturn(CHICKEN_VINDALOO_ORDER);

    given().
            standaloneSetup(configureControllers(orderController)).
            contentType("application/json").
            body(CREATE_ORDER_BODY).
    when().
            post("/orders").
    then().
            statusCode(200).
            body("orderId", equalTo(new Long(OrderDetailsMother.ORDER_ID).intValue()))
    ;
  }

  @Test
  public void shouldReturnNotFoundWhenCreatingOrderForUnknownRestaurant() {
    when(orderService.createOrder(anyLong(), anyLong(), any(), anyList())).thenThrow(new RestaurantNotFoundException(2L));

    given().
            standaloneSetup(configureControllers(orderController)).
            contentType("application/json").
            body(CREATE_ORDER_BODY).
    when().
            post("/orders").
    then().
            statusCode(404)
    ;
  }

  @Test
  public void shouldReturnBadRequestWhenCreatingOrderWithInvalidMenuItem() {
    when(orderService.createOrder(anyLong(), anyLong(), any(), anyList())).thenThrow(new InvalidMenuItemIdException("1"));

    given().
            standaloneSetup(configureControllers(orderController)).
            contentType("application/json").
            body(CREATE_ORDER_BODY).
    when().
            post("/orders").
    then().
            statusCode(400)
    ;
  }

  private StandaloneMockMvcBuilder configureControllers(Object... controllers) {
    CommonJsonMapperInitializer.registerMoneyModule();
    MappingJackson2HttpMessageConverter converter = new MappingJackson2HttpMessageConverter(JSonMapper.objectMapper);
    return MockMvcBuilders.standaloneSetup(controllers).setMessageConverters(converter);
  }

}