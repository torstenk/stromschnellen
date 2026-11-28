package no.kirschner.stromschnellen;

import io.cloudevents.core.builder.CloudEventBuilder;
import io.cloudevents.core.format.EventFormat;
import io.cloudevents.core.provider.EventFormatProvider;
import io.cloudevents.jackson3.JsonFormat;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

class CloudEventJsonFormatTest {

  private final EventFormat format =
      EventFormatProvider.getInstance().resolveFormat(JsonFormat.CONTENT_TYPE);
  private final JsonMapper mapper = JsonMapper.builder().build();

  @Test
  void roundTripsJsonDataAndExtensionsWithJackson3() {
    assertThat(format).isInstanceOf(JsonFormat.class);
    var payload = "{\"\\u00e5rsak\":\"test\",\"values\":[1,2]}".getBytes(UTF_8);
    var event = CloudEventBuilder.v1()
        .withId("event-1")
        .withSource(URI.create("urn:test:stromschnellen"))
        .withType("test.event")
        .withExtension("correlationid", "request-1")
        .withData("application/json", payload)
        .build();

    var decoded = format.deserialize(format.serialize(event));

    assertThat(decoded.getId()).isEqualTo(event.getId());
    assertThat(decoded.getSource()).isEqualTo(event.getSource());
    assertThat(decoded.getType()).isEqualTo(event.getType());
    assertThat(decoded.getDataContentType()).isEqualTo("application/json");
    assertThat(decoded.getExtension("correlationid")).isEqualTo("request-1");
    var data = decoded.getData();
    assertThat(data).isNotNull();
    assertThat(mapper.readTree(data.toBytes())).isEqualTo(mapper.readTree(payload));
  }

  @Test
  void roundTripsBinaryDataAsBase64() {
    assertThat(format).isInstanceOf(JsonFormat.class);
    var payload = new byte[]{0, 1, (byte) 0xff};
    var event = CloudEventBuilder.v1()
        .withId("event-2")
        .withSource(URI.create("urn:test:stromschnellen"))
        .withType("test.binary")
        .withData("application/octet-stream", payload)
        .build();

    var serialized = format.serialize(event);
    var decoded = format.deserialize(serialized);

    assertThat(mapper.readTree(serialized).has("data_base64")).isTrue();
    assertThat(decoded.getDataContentType()).isEqualTo("application/octet-stream");
    var data = decoded.getData();
    assertThat(data).isNotNull();
    assertThat(data.toBytes()).containsExactly(payload);
  }
}
