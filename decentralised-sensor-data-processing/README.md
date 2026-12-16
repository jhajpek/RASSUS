# Decentralised Sensor Data Processing

A peer-to-peer distributed system that monitors sensor readings (NO2 concentration) over time. A
group of equal nodes exchange readings through **Apache Kafka**. Each node generates, exchanges
and processes readings on its own, so no central server processes the data. Each node orders the
readings in time with **scalar** and **vector timestamps**.

The system has two separate applications:

| Application | Directory | Role |
|-------------|-----------|------|
| **Sensor node** | [`sensor/`](sensor/README.md) | Emulated sensor and peer. It registers with the other nodes, publishes its own readings, receives everyone else's and sorts them every 5 s by scalar and vector timestamps |
| **Coordinator node** | [`coordinator/`](coordinator/README.md) | Control node. It starts and stops the whole group of sensors by publishing `Start` and `Stop` commands |

The Kafka broker runs as a third, separate process (see [`docker-compose.yml`](docker-compose.yml)).

## Architecture

```
                                                  ┌──────────┐
                                             ┌───►│ Sensor 1 │
                                             │◄───┤          │
                                             │    └──────────┘
 ┌─────────────┐   Command   ┌────────────┐  │    ┌──────────┐
 │ Coordinator ├────────────►│   Kafka    │◄─┼────┤ Sensor 2 │
 └─────────────┘             │   broker   ├──┼───►│          │
                             │            │  │    └──────────┘
                             │  Command   │  │    ┌──────────┐
                             │  Register  │  │◄───┤ Sensor 3 │
                             │  Readings  │  └───►│          │
                             └────────────┘       └──────────┘

   Coordinator ──► Command                     (producer only)
   Sensor      ──► Register, Readings          (producer)
   Sensor      ◄── Command, Register, Readings (consumer)
```

Nodes never talk to each other directly. All messages go through the Kafka broker on three topics:

| Topic | Producer | Consumers | Message |
|-------|----------|-----------|---------|
| `Command` | coordinator | all sensors | `{"type":"Start"}` / `{"type":"Stop"}` |
| `Register` | every sensor | all sensors | `{"id":1}` |
| `Readings` | every sensor | all sensors | `{"id":2,"reading":478.0,"scalarTimestamp":1793354400123,"vectorTimestamp":{"1":4,"2":7,"3":5}}` |

Both applications declare the three topics as `NewTopic` beans (1 partition, 1 replica). Whichever
application starts first creates them on the broker. With a single partition, Kafka keeps the
messages of one topic in order. It does **not** keep any order **between** topics.

**Each sensor uses its own consumer group** (`sensor<id>-<random UUID>`). If the sensors shared a
group, Kafka would split the partitions between them and each message would reach only one sensor
instead of all of them.

## Scenario

1. **Start Kafka** (`docker compose up -d`).
2. **Start the sensors** (at least 3, each in its own process). Each one:
   1. asks the user for a unique positive integer **id**,
   2. creates a Kafka consumer in its own group with `auto.offset.reset=latest` and subscribes to
      `Command`, `Register` and `Readings`,
   3. keeps polling until Kafka assigns it partitions of all three topics, so it can't miss the
      `Start` message,
   4. waits for `Start`. Readings from other sensors that arrive before this are buffered.
3. **Start the coordinator** and press **Enter**. It publishes `{"type":"Start"}` to `Command`.
4. **Registration.** On `Start`, every sensor publishes `{"id":<id>}` to `Register` and starts
   generating readings right away, without waiting for the other registrations. A sensor learns
   about other sensors from their registrations or from their first reading, whichever arrives
   first. Each new id gets a vector clock component with the value `0`.
5. **Processing loop** on every sensor:
   - **every 1 s:** read the NO2 value from `readings.csv`, increment its own vector clock
     component, stamp the reading with the scalar and vector timestamps and publish it to
     `Readings`
   - **on every received reading:** update the scalar clock (move it forward if the sender's clock
     is ahead) and the vector clock (component-wise max, then increment its own component) and
     store the reading **with its original timestamps**
   - **every 5 s:** sort the readings collected in the last 5 s (its own and received ones) by
     scalar timestamp and by vector timestamp, print both lists and clear them.
6. Press **Enter** in the coordinator again. It publishes `{"type":"Stop"}` and exits.
7. **Stop.** Each sensor stops generating readings, finishes the current poll batch, sorts and prints
   the remaining readings, closes its Kafka consumer and exits.

## Time ordering

| Timestamp | Clock | On send | On receive | Sort order |
|-----------|-------|---------|------------|------------|
| **Scalar** | `EmulatedSystemClock`: physical clock with a random drift of 0 to 19 %, so the sensors' clocks differ | current emulated time | if the received timestamp is ≥ the local time, move the local clock to `received + 1` | ascending by timestamp, then by sensor id |
| **Vector** | `VectorClock`: map `sensor id → counter` | increment own counter | component-wise max with the received vector, then increment own counter | ascending by the sum of all counters, then by sensor id |

The sum of the counters always grows along the happened-before relation (if `a → b` then
`sum(a) < sum(b)`). Sorting by it gives a linear order that respects causality. Concurrent readings
are ordered by sensor id. For more details, see [`sensor/README.md`](sensor/README.md#time-ordering).

## Running

Requirements: **JDK 25** (the Gradle wrapper is included, so Gradle does not need to be installed)
and **Docker** for Kafka (or a local Kafka 4.4.0 installation listening on `localhost:9092`).

```bash
# 1. Kafka broker (localhost:9092)
docker compose up -d

# 2. Sensors: at least 3, each in its own terminal - each asks for its id on startup
cd sensor
./gradlew bootRun        # enter 1
./gradlew bootRun        # enter 2
./gradlew bootRun        # enter 3

# 3. Coordinator: after all sensors print "waiting for Start message", press Enter to start
#    the group and Enter again to stop it
cd coordinator
./gradlew bootRun
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

Sensors can also run on different machines if `spring.kafka.bootstrap-servers` points to a broker
they can all reach.

To stop Kafka: `docker compose down`.

For details on each application, such as the message flow, configuration and internal structure,
see [`sensor/README.md`](sensor/README.md) and [`coordinator/README.md`](coordinator/README.md).

## Tech stack

- Java 25, Gradle
- Spring Boot 4, Spring for Apache Kafka (`KafkaTemplate`, `ConsumerFactory`, `KafkaAdmin`)
- Apache Kafka 4.4.0
- Jackson 3
- Lombok
- JUnit 5, Mockito, AssertJ, Embedded Kafka
