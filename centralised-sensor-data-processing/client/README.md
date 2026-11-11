# Sensor Client

A Spring Boot application that emulates an environmental sensor. It is part of the
[Sensor Data Processing](../README.md) system. The other part is the [web server](../server/README.md).

Each running instance is one sensor and contains three components:

- a **REST client** that talks to the web server (registration, nearest neighbour, storing readings)
- a **gRPC server** that gives its current reading to any sensor that asks for it
- a **gRPC client** that asks its nearest neighbour for that neighbour's reading

The application does not expose an HTTP server (`spring.main.web-application-type: none`). The only
port it listens on is the gRPC port.

## Lifecycle

The lifecycle is managed with Spring `SmartLifecycle`. Components start in ascending phase order and
stop in reverse order.

**On startup:**

1. `@PostConstruct`: load `readings.csv` from the classpath. A gas value of `0` is treated as a
   failed measurement and replaced with `null`. If the file has no rows, the sensor fails to start.
2. **`GrpcServer` (phase 0):** start the gRPC server on `sensor.port`. It starts before
   registration, so other sensors can reach it as soon as it is registered.
3. **`Sensor` (phase 1):**
   1. Pick a random location: latitude in `[45.75, 45.85]`, longitude in `[15.87, 16]`.
   2. Register with the server (`POST /api/sensors`). If this fails, the application stops.
   3. Ask for the nearest neighbour (`GET /api/sensors/{id}/nearest-neighbour`). If the server
      returns one, open a gRPC channel to it. If the response is `204`, the sensor works without
      calibration.
   4. Schedule `processReading` to run every **10 seconds** on a dedicated thread.

**Every 10 s (`processReading`):**

1. **Generate a reading:** the CSV row index is `activeSeconds % numberOfRows`, where
   `activeSeconds` is the time since the sensor started.
2. **Exchange:** if there is a neighbour, call `GetReading` over gRPC with a 2-second deadline.
3. **Calibrate:** average each parameter of the two readings. If one side is missing a value, the
   other side's value is used. If both are missing, the parameter stays `null`.
4. **Store:** `POST /api/sensors/{id}/readings` with the calibrated reading or the uncalibrated
   reading if there is no neighbour or the neighbour did not respond.

Errors in one iteration are logged and do not stop the loop. If the neighbour goes down, the gRPC
call fails, a warning is logged and the sensor continues with uncalibrated readings. The neighbour
is not looked up again.

**On shutdown:** the scheduler stops (3 s grace period), then the gRPC channel to the neighbour
closes, then the gRPC server stops.

## gRPC contract

`src/main/proto/reading.proto`:

```protobuf
syntax = "proto3";

service ReadingExchangeService {
  rpc GetReading (ReadingRequest) returns (ReadingResponse);
}

message ReadingRequest {}

message ReadingResponse {
  double temperature = 1;
  double pressure = 2;
  double humidity = 3;
  optional double co = 4;
  optional double no2 = 5;
  optional double so2 = 6;
}
```

It is a unary RPC with an empty request. The gas fields are `optional`, so the receiver can tell a
**missing** value (`hasCo() == false`) apart from `0.0`. Each sensor measures only two of the three
gases.

The Java classes are generated during the build by the `com.google.protobuf` Gradle plugin, so you
do not need to run `protoc` by hand.

## REST calls to the server

| When | Request |
|------|---------|
| Startup | `POST /api/sensors` with `{latitude, longitude, ip, port}` |
| Startup | `GET /api/sensors/{id}/nearest-neighbour` (`204` means no neighbour) |
| Every 10 s | `POST /api/sensors/{id}/readings` with the reading |

These calls use Spring's `RestClient`, configured with the base URL from `sensor.web-server-base-url`.

## Project structure

```
src/main/java/hr/fer/tel/rassus/sensor
├── config/      SensorProperties, RestClient bean
├── core/        Sensor: lifecycle, processing loop, calibration
├── dto/         Records shared in shape with the server
├── exception/   IllegalSensorStateException
├── grpc/        GrpcServer, GrpcClient, ReadingExchangeService
├── http/        HttpClient: REST calls to the web server
└── util/        CsvUtils (Jackson CSV), GeographyUtils (random location)
src/main/proto/        reading.proto
src/main/resources/    application.yml, readings.csv
```

## Configuration

`src/main/resources/application.yml`, properties bound to the `SensorProperties` record and validated
at startup:

| Property | Default | Description |
|----------|---------|-------------|
| `sensor.web-server-base-url` | `http://localhost:8080` | URL of the web server |
| `sensor.ip` | `localhost` | IP address sent to the server during registration |
| `sensor.port` | `8081` | gRPC server port, also sent during registration |
| `sensor.readings-file` | `readings.csv` | Classpath CSV file with readings |

Any property can be overridden from the command line.

## Running

Start the [server](../server/README.md) first, then run as many sensors as you want. Each one needs
its own port:

```bash
./gradlew bootRun                                # sensor on gRPC port 8081
./gradlew bootRun --args='--sensor.port=8082'
./gradlew bootRun --args='--sensor.port=8083'
```

Stop a sensor with `Ctrl+C`. It shuts down cleanly.
