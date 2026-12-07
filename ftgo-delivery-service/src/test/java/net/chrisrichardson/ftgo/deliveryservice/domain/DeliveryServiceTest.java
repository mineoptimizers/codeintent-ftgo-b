package net.chrisrichardson.ftgo.deliveryservice.domain;

import net.chrisrichardson.ftgo.deliveryservice.api.web.DeliveryActionType;
import net.chrisrichardson.ftgo.deliveryservice.api.web.DeliveryState;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

public class DeliveryServiceTest {

  private static final long COURIER_ID = 101L;
  private static final long ORDER_ID = 102L;
  private static final long RESTAURANT_ID = 103L;
  private static final LocalDateTime READY_BY = LocalDateTime.now();

  private Courier courier;

  private RestaurantRepository restaurantRepository;
  private DeliveryRepository deliveryRepository;
  private CourierRepository courierRepository;
  private DeliveryService deliveryService;
  private Restaurant restaurant;

  private static final net.chrisrichardson.ftgo.common.Address NEW_PICKUP_ADDRESS =
          new net.chrisrichardson.ftgo.common.Address("9 New Street", null, "Oakland", "CA", "94612");

  @Before
  public void setUp() {
    this.restaurantRepository = mock(RestaurantRepository.class);
    this.deliveryRepository = mock(DeliveryRepository.class);
    this.courierRepository = mock(CourierRepository.class);
    this.courier = Courier.create(COURIER_ID);
    this.restaurant = mock(Restaurant.class);

    this.deliveryService = new DeliveryService(restaurantRepository, deliveryRepository, courierRepository);

  }

  @Test
  public void shouldCreateCourier() {
    when(courierRepository.findOrCreateCourier(COURIER_ID)).thenReturn(courier);
    deliveryService.noteAvailable(COURIER_ID);
    assertTrue(courier.isAvailable());
  }

  // should Create Restaurant

  @Test
  public void shouldCreateDelivery() {

    when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(restaurant));
    when(restaurant.getAddress()).thenReturn(DeliveryServiceTestData.PICKUP_ADDRESS);
    deliveryService.createDelivery(ORDER_ID, RESTAURANT_ID, DeliveryServiceTestData.DELIVERY_ADDRESS);

    ArgumentCaptor<Delivery> arg = ArgumentCaptor.forClass(Delivery.class);
    verify(deliveryRepository).save(arg.capture());

    Delivery delivery  = arg.getValue();
    assertNotNull(delivery);

    assertEquals(ORDER_ID, delivery.getId());
    assertEquals(DeliveryState.PENDING, delivery.getState());
    assertEquals(RESTAURANT_ID, delivery.getRestaurantId());
    assertEquals(DeliveryServiceTestData.PICKUP_ADDRESS, delivery.getPickupAddress());
    assertEquals(DeliveryServiceTestData.DELIVERY_ADDRESS, delivery.getDeliveryAddress());

  }

  @Test
  public void shouldScheduleDelivery() {
    Delivery delivery = Delivery.create(ORDER_ID, RESTAURANT_ID, DeliveryServiceTestData.PICKUP_ADDRESS, DeliveryServiceTestData.DELIVERY_ADDRESS);

    when(deliveryRepository.findById(ORDER_ID)).thenReturn(Optional.of(delivery));
    when(deliveryRepository.findRestaurantIdById(ORDER_ID)).thenReturn(Optional.of(RESTAURANT_ID));
    when(deliveryRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(delivery));
    when(restaurantRepository.findByIdForUpdate(RESTAURANT_ID)).thenReturn(Optional.of(Restaurant.create(RESTAURANT_ID, "Ajanta", DeliveryServiceTestData.PICKUP_ADDRESS)));
    when(courierRepository.findAllAvailableIds()).thenReturn(Collections.singletonList(COURIER_ID));
    when(courierRepository.findByIdForUpdate(COURIER_ID)).thenReturn(Optional.of(courier));

    deliveryService.scheduleDelivery(ORDER_ID, READY_BY);

    assertEquals(DeliveryState.SCHEDULED, delivery.getState());
    assertSame(courier.getId(), delivery.getAssignedCourier());

    List<Action> actions = courier.getPlan().getActions();
    assertEquals(2, actions.size());
    assertEquals(DeliveryActionType.PICKUP, actions.get(0).getType());
    assertEquals(DeliveryServiceTestData.PICKUP_ADDRESS, actions.get(0).getAddress());
    assertEquals(DeliveryActionType.DROPOFF, actions.get(1).getType());
    assertEquals(DeliveryServiceTestData.DELIVERY_ADDRESS, actions.get(1).getAddress());
  }

  @Test
  public void shouldCreateDeliveryForRestaurantWithoutAddress() {
    when(restaurantRepository.findById(RESTAURANT_ID)).thenReturn(Optional.of(Restaurant.create(RESTAURANT_ID, "Ajanta", null)));

    deliveryService.createDelivery(ORDER_ID, RESTAURANT_ID, DeliveryServiceTestData.DELIVERY_ADDRESS);

    ArgumentCaptor<Delivery> arg = ArgumentCaptor.forClass(Delivery.class);
    verify(deliveryRepository).save(arg.capture());

    Delivery delivery = arg.getValue();
    assertEquals(DeliveryState.PENDING, delivery.getState());
    assertNull(delivery.getPickupAddress());
  }

  @Test
  public void shouldHoldDeliveryUntilRestaurantHasAddress() {
    Delivery delivery = Delivery.create(ORDER_ID, RESTAURANT_ID, null, DeliveryServiceTestData.DELIVERY_ADDRESS);

    when(deliveryRepository.findById(ORDER_ID)).thenReturn(Optional.of(delivery));
    when(deliveryRepository.findRestaurantIdById(ORDER_ID)).thenReturn(Optional.of(RESTAURANT_ID));
    when(deliveryRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(delivery));
    Restaurant restaurantWithoutAddress = Restaurant.create(RESTAURANT_ID, "Ajanta", null);
    when(restaurantRepository.findByIdForUpdate(RESTAURANT_ID)).thenReturn(Optional.of(restaurantWithoutAddress));
    when(courierRepository.findAllAvailableIds()).thenReturn(Collections.singletonList(COURIER_ID));
    when(courierRepository.findByIdForUpdate(COURIER_ID)).thenReturn(Optional.of(courier));

    deliveryService.scheduleDelivery(ORDER_ID, READY_BY);

    assertEquals(DeliveryState.PENDING, delivery.getState());
    assertNull(delivery.getAssignedCourier());
    assertTrue(courier.getPlan().getActions().isEmpty());

    when(deliveryRepository.findIdsByRestaurantIdAndStateIn(RESTAURANT_ID, Arrays.asList(DeliveryState.PENDING, DeliveryState.SCHEDULED))).thenReturn(Collections.singletonList(ORDER_ID));

    deliveryService.noteRestaurantAddress(RESTAURANT_ID, DeliveryServiceTestData.PICKUP_ADDRESS);

    assertEquals(DeliveryState.SCHEDULED, delivery.getState());
    assertEquals(DeliveryServiceTestData.PICKUP_ADDRESS, delivery.getPickupAddress());
    assertEquals(DeliveryServiceTestData.PICKUP_ADDRESS, courier.getPlan().getActions().get(0).getAddress());
    assertEquals(DeliveryServiceTestData.PICKUP_ADDRESS, restaurantWithoutAddress.getAddress());
  }

  @Test
  public void shouldMovePendingDeliveriesToTheNewAddress() {
    Delivery delivery = Delivery.create(ORDER_ID, RESTAURANT_ID, DeliveryServiceTestData.PICKUP_ADDRESS, DeliveryServiceTestData.DELIVERY_ADDRESS);
    Restaurant restaurantAtOldAddress = Restaurant.create(RESTAURANT_ID, "Ajanta", DeliveryServiceTestData.PICKUP_ADDRESS);

    when(restaurantRepository.findByIdForUpdate(RESTAURANT_ID)).thenReturn(Optional.of(restaurantAtOldAddress));
    when(deliveryRepository.findIdsByRestaurantIdAndStateIn(RESTAURANT_ID, Arrays.asList(DeliveryState.PENDING, DeliveryState.SCHEDULED))).thenReturn(Collections.singletonList(ORDER_ID));
    when(deliveryRepository.findById(ORDER_ID)).thenReturn(Optional.of(delivery));
    when(deliveryRepository.findRestaurantIdById(ORDER_ID)).thenReturn(Optional.of(RESTAURANT_ID));
    when(deliveryRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(delivery));
    when(courierRepository.findAllAvailableIds()).thenReturn(Collections.singletonList(COURIER_ID));
    when(courierRepository.findByIdForUpdate(COURIER_ID)).thenReturn(Optional.of(courier));

    deliveryService.noteRestaurantAddress(RESTAURANT_ID, NEW_PICKUP_ADDRESS);

    assertEquals(DeliveryState.PENDING, delivery.getState());
    assertEquals(NEW_PICKUP_ADDRESS, delivery.getPickupAddress());

    deliveryService.scheduleDelivery(ORDER_ID, READY_BY);

    assertEquals(DeliveryState.SCHEDULED, delivery.getState());
    assertEquals(NEW_PICKUP_ADDRESS, courier.getPlan().getActions().get(0).getAddress());
  }

  @Test
  public void shouldMoveScheduledPickupsToTheNewAddress() {
    Delivery delivery = Delivery.create(ORDER_ID, RESTAURANT_ID, DeliveryServiceTestData.PICKUP_ADDRESS, DeliveryServiceTestData.DELIVERY_ADDRESS);
    when(deliveryRepository.findById(ORDER_ID)).thenReturn(Optional.of(delivery));
    when(deliveryRepository.findRestaurantIdById(ORDER_ID)).thenReturn(Optional.of(RESTAURANT_ID));
    when(deliveryRepository.findByIdForUpdate(ORDER_ID)).thenReturn(Optional.of(delivery));
    when(restaurantRepository.findByIdForUpdate(RESTAURANT_ID)).thenReturn(Optional.of(Restaurant.create(RESTAURANT_ID, "Ajanta", DeliveryServiceTestData.PICKUP_ADDRESS)));
    when(courierRepository.findAllAvailableIds()).thenReturn(Collections.singletonList(COURIER_ID));
    when(courierRepository.findByIdForUpdate(COURIER_ID)).thenReturn(Optional.of(courier));
    deliveryService.scheduleDelivery(ORDER_ID, READY_BY);

    when(deliveryRepository.findIdsByRestaurantIdAndStateIn(RESTAURANT_ID, Arrays.asList(DeliveryState.PENDING, DeliveryState.SCHEDULED))).thenReturn(Collections.singletonList(ORDER_ID));
    when(courierRepository.findByIdForUpdate(COURIER_ID)).thenReturn(Optional.of(courier));

    deliveryService.noteRestaurantAddress(RESTAURANT_ID, NEW_PICKUP_ADDRESS);

    assertEquals(NEW_PICKUP_ADDRESS, delivery.getPickupAddress());
    List<Action> actions = courier.getPlan().getActions();
    assertEquals(DeliveryActionType.PICKUP, actions.get(0).getType());
    assertEquals(NEW_PICKUP_ADDRESS, actions.get(0).getAddress());
    assertEquals(DeliveryServiceTestData.DELIVERY_ADDRESS, actions.get(1).getAddress());
  }

}
