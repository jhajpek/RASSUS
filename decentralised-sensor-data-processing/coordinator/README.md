# Coordinator

A Spring Boot console application that starts and stops the group of sensor nodes. It is part of the
[Decentralised Sensor Data Processing](../README.md) system. The other part is the
[sensor node](../sensor/README.md).

The coordinator is **only a Kafka producer**. It publishes control messages to the `Command` topic
and does not take part in exchanging or processing sensor readings. The Kafka broker and the
coordinator are two separate processes.

The application does not expose an HTTP server. It only connects to the Kafka broker.

## Lifecycle

`CoordinatorRunner` (a `CommandLineRunner`) is driven by the **Enter** key:

1. **Startup.** Spring creates the `KafkaTemplate` and `KafkaAdmin`. If the topics `Command`,
   `Register` and `Readings` do not exist yet, they are created (1 partition, 1 replica each).
2. The coordinator logs `Run all sensors then press Enter to send the message START...` and waits.
   Before pressing Enter, start all [sensors](../sensor/README.md#running) and wait until each one
   logs that it is waiting for the `Start` message. Only then are they sure to receive it.
3. **Enter → Start.** It publishes `{"type":"Start"}` to `Command`. On this message every sensor
   registers on `Register` and starts sending readings on `Readings`.
4. **Enter → Stop.** It publishes `{"type":"Stop"}` to `Command`. On this message every sensor stops
   generating readings, prints the final sorted lists and exits.
5. The coordinator logs `Coordinator has stopped running.` and **exits**.

The assignment assumes that the group of sensors does not change after `Start`. Sensors started
later are not supported.

## Control messages

| Command | Topic | Message |
|---------|-------|---------|
| Start | `Command` | `{"type":"Start"}` |
| Stop | `Command` | `{"type":"Stop"}` |

`CommandType` (`START`, `STOP`) turns into `"Start"` / `"Stop"` through `toString()`.
`CommandService.send()` sends the message **synchronously**. It waits up to **5 s** for the broker to
acknowledge it and logs the topic, partition and offset of the record. If the broker does not
acknowledge it in time, the exception stops the coordinator, so a command is never lost without an
error.

## Project structure

```
src/main/java/hr/fer/tel/rassus/coordinator
├── config/        TopicConfig (topic names + NewTopic beans)
├── core/          CoordinatorRunner (Enter → Start, Enter → Stop)
├── enumeration/   CommandType
└── service/       CommandService (publishes to the Command topic)
src/main/resources/    application.yaml
```

## Configuration

`src/main/resources/application.yaml`:

| Property | Default | Description |
|----------|---------|-------------|
| `spring.kafka.bootstrap-servers` | `localhost:9092` | Kafka broker address |

Producer serializers are Spring Boot's defaults (`StringSerializer` for key and value). The message
is built as a JSON string.

## Running

Start [Kafka](../README.md#running) and all sensors first, then:

```bash
./gradlew bootRun
```

`bootRun` passes standard input to the application (`standardInput = System.in` in
`build.gradle`), so Enter can be pressed in the Gradle console. You can also build a jar and run it
directly:

```bash
./gradlew bootJar
java -jar build/libs/coordinator-node-0.0.1-SNAPSHOT.jar
```

## Testing

```bash
./gradlew test
```

Tests in `src/test` (the `test` profile turns off `CoordinatorRunner` and points Kafka at an
Embedded Kafka broker):

- `config/`: the three topics are created on startup
- `core/`: `Start` is sent after the first Enter and `Stop` after the second, extra input is
  ignored and input that ends early fails
- `service/`: `Start` and `Stop` messages actually arrive on the `Command` topic
