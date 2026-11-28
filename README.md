# Rapids, Rivers, Sources and Ponds

[![Java](https://img.shields.io/badge/Java-25-brightgreen)](https://adoptium.net/temurin/releases/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2.0-brightgreen)](https://spring.io/projects/spring-boot)
[![CloudEvents SDK](https://img.shields.io/badge/CloudEvents%20SDK-5.1.0-brightgreen)](https://github.com/cloudevents/sdk-java)
[![Spring Cloud Stream](https://img.shields.io/badge/Spring%20Cloud%20Stream-5.1.0-brightgreen)](https://spring.io/projects/spring-cloud-stream)
[![Kafka](https://img.shields.io/badge/Kafka-Enabled-blue)](https://kafka.apache.org/)
[![RabbitMQ](https://img.shields.io/badge/RabbitMQ-Enabled-blue)](https://www.rabbitmq.com/)
[![Pulsar](https://img.shields.io/badge/Pulsar-Enabled-blue)](https://pulsar.apache.org/)

Version 1.1.0 requires Java 25 and Spring Boot 4.2.0 to build and use this library.

Spring Cloud 2026.0.0 manages Spring Cloud Stream 5.1.0. CloudEvents SDK 5.1.0
uses the `cloudevents-json-jackson3` module for JSON serialization.
Kafka compression dependencies use LZ4 1.11.4 and Snappy 1.1.10.9 for security fixes.

## Publishing

GitHub Packages publishing runs only for pushed release tags, such as `v1.1.0`,
not for pushes to `main`. The tag must match the Maven version and reference
a commit on `main`. Increment the Maven version for each release; published
release versions cannot be overwritten.

## Overview
How can I adapt Fred George's original idea of Rapids, Rivers, and Ponds simply and easily?

## Fred George's idea

* rapids are a PubSub channel that components publish events to
* rivers are Selective Consumers that forward events to a dedicated topic (or queue)
* Message Endpoints, e.g., Event-driven Consumers, subscribe to the rivers
  and process the events. 
  They may create new events and publish them on the rapid, or they might 
  update a database, which could be considered a Pond, or they might do something else.

As I understand it, Fred George envisioed the rivers to use a seperate channel from the rapid(s).

## Orchestration vs Choreography

Rapids and Rivers are an example of micro service [Orchestration](https://camunda.com/blog/2023/02/orchestration-vs-choreography/#what-is-choreography-arlk) .



## The adaptation

![img.png](img.png) T


_**River**s are both a [Selective Consumer](https://www.enterpriseintegrationpatterns.com/patterns/messaging/MessageSelector.html) and [Publisher](https://www.enterpriseintegrationpatterns.com/patterns/messaging/PublishSubscribeChannel.html) of [Event Message](https://www.enterpriseintegrationpatterns.com/patterns/messaging/EventMessage.html)s 
on the **Rapids**, their shared [PubSub channel](https://www.enterpriseintegrationpatterns.com/patterns/messaging/PublishSubscribeChannel.html)._

or to put it the other way around:

_The **Rapids** are a [PubSub channel](https://www.enterpriseintegrationpatterns.com/patterns/messaging/PublishSubscribeChannel.html) shared by **River**s, which are both a [Selective Consumer](https://www.enterpriseintegrationpatterns.com/patterns/messaging/MessageSelector.html) and [Publisher](https://www.enterpriseintegrationpatterns.com/patterns/messaging/PublishSubscribeChannel.html) of its [Event Message](https://www.enterpriseintegrationpatterns.com/patterns/messaging/EventMessage.html)s._

I chose [CloudEvents](https://cloudevents.io/) for the event model and use [Spring Cloud Stream](https://spring.io/projects/spring-cloud-stream)
to implement the Rapids and Rivers and Ponds.

### The Rapids

The implementation is agnostic to the PubSub system chosen. I develop using

* Apache Kafka

but I also test with

* Broadcom RabbitMQ
* Apache Pulsar

which are supported by Spring Cloud Stream and can be configured in the application.yaml, i.e.,
without changing the code.

The Rapids are just a common destination name in the Spring Cloud stream configuration.

```properties
spring.cloud.function.definition=anEventRiver
dpring.cloud.stream.bindings.anEventRiver-in-0.destination=${KAFKA_RAPID_TOPIC:rapids}
spring.cloud.stream.bindings.anEventRiver-out-0.destination=${KAFKA_RAPID_TOPIC:rapids}
spring.cloud.stream.bindings.anEventRiver-in-0.group=anEventRiver-group
spring.cloud.stream.kafka.binder.brokers=${KAFKA_BROKERS:localhost:9092}
```
### The River(s)

Unlike Fred George's original idea, the River(s) are not a separate channel from the Rapids.12

A `River` is created by calling the default method of the `River` interface, `aRiver()`,
with a Predicate<CloudEvent> and a Function<CloudEvent, CloudEvent> as arguments.

```mermaid
classDiagram
    class River {
        <<interface>>
        +Function<CloudEvent, CloudEvent> aRiver(Predicate<CloudEvent> filter, Function<CloudEvent, CloudEvent> process)
    }

    class EventRiver {
        +Function<CloudEvent, CloudEvent> anEventRiver()
    }

    River <|.. EventRiver
```

### Example

```java
@Component
 public class EventRiver implements River {
   @Bean
   public Function<CloudEvent, CloudEvent> anEventRiver() {
     return aRiver(
       ce -> "event".equals(ce.getType()),
       ce -> CloudEventBuilder.v1(ce).withId(UUID.randomUUID().toString()).withType("event.processed").build()
     );
   }
 }
```

### The events

While Nav uses a proprietary event model that could have been inspired by Rich Hickey's approach to data in Clojure, I chose [CloudEvents](https://cloudevents.io/) for the event model and use [Spring Cloud Stream](https://spring.io/projects/spring-cloud-stream).
CloudEvents offers a standard way to describe event data in a common way, and SDKs for different languages to work with them.

### Polyglot

While the above implementation suits the JVM implementation for Java and Kotlin, the same pattern can be implemented in other languages, e.g., Python, using the CloudEvents SDKs for those languages.
Since our team uses Python a lot, I will also implement the same pattern in Python using the CloudEvents SDK for Python.

Time permitting, I will also implement the same pattern in Go using the CloudEvents SDK for Clojure.