# Sensor Node

A Spring Boot application that emulates an NO2 sensor and acts as one equal node of the
[Decentralised Sensor Data Processing](../README.md) system. The other part is the
[coordinator](../coordinator/README.md).

Each running instance is one sensor and is both a:

- **Kafka producer** that publishes its registration to `Register` and its readings to `Readings`
- **Kafka consumer** that receives commands from `Command`, and registrations and readings of all
  other sensors from `Register` and `Readings`

Sensors never talk to each other directly. Each one processes the data it receives **on its own**.
It keeps a scalar and a vector clock and every 5 s prints the readings sorted by both timestamps.

The application does not expose an HTTP server. It only connects to the Kafka broker.

## Lifecycle

`SensorRunner` (a `CommandLineRunner`) reads the id from standard input and passes it to
`SensorNode.run(id)`. The whole node runs in **one thread, the main thread**, in a single
poll loop. So the clocks and reading lists are never accessed concurrently.

The sensor has three states (`SensorState`):

```
            Start                    Stop
  READY ───────────────► RUNNING ───────────────► STOPPED
    │                                                ▲
    └────────────────────── Stop ────────────────────┘
```

### 1. Initialisation (`READY`)

1. The user enters a **unique positive integer id**. Invalid input (`abc`, `0`, `-3`) is rejected
   and the user is asked again.
2. A Kafka consumer is created with its own consumer group `sensor<id>-<random UUID>`. A new UUID
   on every start means that each process gets a fresh group, so every sensor receives **all**
   messages. With `auto.offset.reset: latest`, a new group starts reading from the current end of
   each topic, so old messages from earlier runs are ignored.
3. The consumer subscribes to `Command`, `Register` and `Readings`.
4. The sensor calls `poll()` **until Kafka assigns it partitions of all three topics**. Only then
   does it log `waiting for Start message`. This guarantees that the coordinator's `Start` can't be
   missed.
5. While in `READY`:
   - `Register` messages are processed normally (the vector clock gets a new `0` component).
   - `Readings` messages from other sensors are **buffered** in `pendingReadings`.

### 2. Start (`READY → RUNNING`)

On `{"type":"Start"}` from `Command` (`CommandService`):

1. Add its own component to the vector clock with the value `0`, and publish `{"id":<id>}` to
   `Register`.
2. Start the reading generator from a **random row** of the CSV file, so different sensors don't
   send the same sequence of values.
3. Process all buffered readings (update the clocks and store them), then clear the buffer.
4. Switch to `RUNNING`. The first reading is published in the same loop iteration.

The sensor does **not** wait for other sensors to register. Registrations and readings come from
different topics, so a sensor may learn about another one from its reading first. Either way, that
sensor's vector component starts at `0`. Components missing from a received vector are also treated
as `0`.

A repeated `Start` is ignored.

### 3. Processing loop (`RUNNING`)

Each iteration of the loop:

1. `poll()` with a `100 ms` timeout and handle every record by topic:

   | Topic | Handler | Action |
   |-------|---------|--------|
   | `Command` | `CommandService` | `Start` / `Stop`: change state |
   | `Register` | `RegistrationService` | add the sender's vector component with the value `0` if it doesn't exist yet (own registration is ignored) |
   | `Readings` | `ReadingService` | update the clocks and store the reading (see below) |

   A message that is not valid JSON is logged and skipped. The rest of the batch is still processed.

2. **Every 1 s (`reading-interval`): send a reading.**
   1. Increment its own vector clock component.
   2. Read the NO2 value from `readings.csv` (see [Reading generation](#reading-generation)).
   3. Build a `ReadingMessage` with the current scalar time (`EmulatedSystemClock.currentTimeMillis()`)
      and a copy of the vector clock.
   4. Store it in the local list and publish it to `Readings`.

3. **On a received reading** from another sensor:
   1. Update the scalar clock: `updateSystemClockOffsetIfBehind(scalarTimestamp)`.
   2. Update the vector clock: component-wise max with the received vector, then increment its own
      component.
   3. Store the reading **with its original timestamps** from the message.

   Kafka also delivers the sensor's own messages back to it. They are ignored, because the reading is
   already stored locally when it is sent. A reading with `id ≤ 0` or no `vectorTimestamp` is
   logged as invalid and dropped.

4. **Every 5 s (`sort-interval`): sort and print.** The readings collected since the last sort (own
   and received) are printed twice, sorted by scalar timestamp and by vector timestamp. Then the
   list is cleared.

### 4. Stop (`RUNNING → STOPPED`)

On `{"type":"Stop"}`:

1. The state changes to `STOPPED`, so no more readings are generated or sent.
2. The rest of the **current poll batch** is still handled. Readings in it are processed and
   included in the final sort.
3. The remaining readings are sorted and printed one last time.
4. The Kafka consumer is closed, `run` returns and the process exits.

Kafka does not guarantee ordering between topics, so different sensors may stop with slightly
different sets of readings.

## Time ordering

### Scalar timestamp: `EmulatedSystemClock`

The provided clock emulates a physical clock that **drifts**. Every instance picks a random
`jitter` in `[0, 0.19]` and returns

```
startTime + round(elapsed · (1 + jitter)^(elapsed / 1000)) + offset
```

so sensors on the same machine still have different clocks that drift further apart over time.

The class was extended with an `offset` and `updateSystemClockOffsetIfBehind(received)`. This
applies the **Lamport rule** to a physical clock: if a received timestamp is greater than or equal
to the local time, the local clock is moved forward to `received + 1`. A reading is therefore
always received at a later local time than it was sent. The clock never moves backwards.

Sorting: ascending by `scalarTimestamp`, ties broken by sensor `id`.

### Vector timestamp: `VectorClock`

A `Map<sensorId, counter>`. The number of sensors does not need to be known in advance, and
components are added as sensors are discovered.

| Event | Rule |
|-------|------|
| Own registration / other sensor's registration | add the component with the value `0` if it doesn't exist yet |
| Send a reading | `V[self] += 1` |
| Receive a reading with vector `W` | `V[k] = max(V[k], W[k])` for every `k`, then `V[self] += 1` |

`getCounterVector()` returns an immutable, id-sorted copy (`TreeMap`), so the vector placed in a
message can't change later.

Sorting: ascending by the **sum of all counters**, ties broken by sensor `id`. If `a → b`
(happened-before), then every component of `b` is ≥ the matching component of `a` and at least one
is greater. So `sum(a) < sum(b)`, and the order is a linear order that respects causality.
Concurrent readings are ordered by their sums and then by id.

### Example output

```
Sensor with id=1 readings sorted by scalar timestamp:
	ReadingMessage[id=1, reading=478.0, scalarTimestamp=1793354400123, vectorTimestamp={1=4, 2=6, 3=5}]
	ReadingMessage[id=3, reading=277.0, scalarTimestamp=1793354400456, vectorTimestamp={1=3, 2=6, 3=6}]
	...
Sensor with id=1 readings sorted by vector timestamp:
	...
```

## Reading generation

`ReadingGenerator<T>` (abstract) loads the CSV file from the classpath when the application
starts, skipping the header. `NO2ReadingGenerator` reads only the **NO2 column** (index 4):

```
row = activeSeconds % numberOfRows
```

`activeSeconds` is the time since generation started. `startGeneration()` (called on `Start`) moves
the start time back by a random number of seconds, so each sensor starts at a random row. An empty
NO2 cell is sent as `null`.

## Messages

All messages are JSON strings (`String` key and value serializers), produced and parsed with
Jackson through the records in `dto/`:

| Record | Topic | Example |
|--------|-------|---------|
| `CommandMessage(CommandType type)` | `Command` (consumed only) | `{"type":"Start"}` |
| `RegisterMessage(int id)` | `Register` | `{"id":1}` |
| `ReadingMessage(int id, Double reading, long scalarTimestamp, Map<Integer,Integer> vectorTimestamp)` | `Readings` | `{"id":1,"reading":478.0,"scalarTimestamp":1793354400123,"vectorTimestamp":{"1":4,"2":6,"3":5}}` |

`CommandType` maps `START`/`STOP` to the JSON values `"Start"`/`"Stop"` with `@JsonProperty`.
Messages are sent asynchronously by `KafkaMessageService`. A failed send is logged and does not
stop the sensor.

## Project structure

```
src/main/java/hr/fer/tel/rassus/sensor
├── clock/         EmulatedSystemClock (scalar), VectorClock (vector + comparator)
├── config/        SensorProperties, TopicConfig (topic names + NewTopic beans), JacksonConfig
├── core/          SensorRunner (reads id from stdin), SensorNode (consumer, poll loop, routing)
├── dto/           CommandMessage, RegisterMessage, ReadingMessage
├── enumeration/   CommandType, SensorState
├── reading/       ReadingGenerator (CSV loading), impl/NO2ReadingGenerator
└── service/       CommandService, RegistrationService, ReadingService, KafkaMessageService
src/main/resources/    application.yaml, readings.csv
```

Message flow: **`SensorNode` (poll) → `CommandService` / `RegistrationService` / `ReadingService`
→ `VectorClock`, `EmulatedSystemClock`, `KafkaMessageService` → Kafka**.

## Configuration

`src/main/resources/application.yaml`. The `sensor.*` properties are bound to the
`SensorProperties` record:

| Property | Default | Description |
|----------|---------|-------------|
| `spring.kafka.bootstrap-servers` | `localhost:9092` | Kafka broker address |
| `spring.kafka.consumer.auto-offset-reset` | `latest` | A new consumer group starts at the end of each topic |
| `sensor.readings-file` | `readings.csv` | Classpath CSV file with readings |
| `sensor.poll-timeout` | `100ms` | Timeout of one `poll()` call |
| `sensor.reading-interval` | `1s` | How often a reading is generated and sent |
| `sensor.sort-interval` | `5s` | How often readings are sorted and printed |

Any property can be overridden from the command line, e.g.
`./gradlew bootRun --args='--spring.kafka.bootstrap-servers=192.168.1.10:9092'`.

## Running

Start [Kafka](../README.md#running) first, then run as many sensors as you want (at least 3), each
in its own terminal:

```bash
./gradlew bootRun        # then enter the id, e.g. 1
```

`bootRun` passes standard input to the application (`standardInput = System.in` in
`build.gradle`), so the id can be typed in the Gradle console. You can also build a jar and run it
directly:

```bash
./gradlew bootJar
java -jar build/libs/sensor-node-0.0.1-SNAPSHOT.jar
```

Once every sensor logs `waiting for Start message from Command topic`, start the
[coordinator](../coordinator/README.md).

## Testing

```bash
./gradlew test
```

Tests in `src/test`:

- `clock/`: Lamport offset correction of `EmulatedSystemClock`, `VectorClock` initialisation,
  increment, merge (max) and sum-based comparator
- `config/`: topics are created on startup (Embedded Kafka)
- `core/`: `SensorNode` poll loop (waiting for partition assignment, routing by topic, reading
  interval, skipping invalid JSON, final sort and closing the consumer on stop), `SensorRunner` id
  input validation
- `reading/`: NO2 generator returns the same reading after 100 s (row wrap-around)
- `service/`: start/stop state transitions, registration, sending/receiving/buffering readings,
  ignoring own and invalid readings, sorting by scalar and vector timestamps, JSON serialization
