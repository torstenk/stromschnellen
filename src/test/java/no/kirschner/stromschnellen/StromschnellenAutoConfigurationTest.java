package no.kirschner.stromschnellen;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class StromschnellenAutoConfigurationTest {

  private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
      .withConfiguration(AutoConfigurations.of(StromschnellenAutoConfiguration.class));

  @Test
  void bindsPropertiesAndConfiguresStream() {
    contextRunner
        .withPropertyValues(
            "stromschnelle.name=TestRapid",
            "stromschnelle.fluss=TestRiver",
            "KAFKA_RAPID_TOPIC=test-topic",
            "KAFKA_BROKERS=broker:9092")
        .run(context -> {
          assertThat(context).hasNotFailed();
          Map<?, ?> properties = context.getBean("streamProperties", Map.class);
          assertThat(properties.get("spring.cloud.function.definition")).isEqualTo("testriver");
          assertThat(properties.get("spring.cloud.stream.bindings.testriver-in-0.destination"))
              .isEqualTo("test-topic");
          assertThat(properties.get("spring.cloud.stream.bindings.testriver-out-0.destination"))
              .isEqualTo("test-topic");
          assertThat(properties.get("spring.cloud.stream.bindings.testriver-in-0.group"))
              .isEqualTo("testriver-group");
          assertThat(properties.get("spring.cloud.stream.kafka.binder.brokers"))
              .isEqualTo("broker:9092");
        });
  }

  @Test
  void preservesCustomStreamProperties() {
    contextRunner
        .withUserConfiguration(CustomStreamPropertiesConfiguration.class)
        .run(context -> {
          assertThat(context).hasNotFailed().doesNotHaveBean("streamProperties");
          assertThat(context.getBean("customStreamProperties")).isEqualTo(Map.of("custom", "value"));
        });
  }

  @Configuration(proxyBeanMethods = false)
  static class CustomStreamPropertiesConfiguration {
    @Bean
    Map<String, String> customStreamProperties() {
      return Map.of("custom", "value");
    }
  }
}
