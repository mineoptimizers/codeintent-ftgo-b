package net.chrisrichardson.ftgo.restaurantservice.events;

import net.chrisrichardson.ftgo.common.Address;
import net.chrisrichardson.ftgo.common.CommonJsonMapperInitializer;
import net.chrisrichardson.ftgo.testutil.jsonschema.ValidatingJSONMapper;
import org.json.JSONException;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

public class RestaurantAddressUpdatedSerializationTest {

  static {
    CommonJsonMapperInitializer.registerMoneyModule();
  }

  @Test
  public void shouldSerialize() throws JSONException {
    ValidatingJSONMapper mapper = ValidatingJSONMapper.forSchema("/ftgo-restaurant-service-api-spec/messages/RestaurantAddressUpdated.json");

    String json = mapper.toJSON(new RestaurantAddressUpdated(new Address("1 Main Street", "Unit 99", "Oakland", "CA", "94611")));

    assertTrue(json.contains("\"street1\":\"1 Main Street\""));
  }
}
