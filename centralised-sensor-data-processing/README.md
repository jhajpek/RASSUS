# Centralised Sensor Data Processing

A centralised distributed system for monitoring environmental parameters (temperature, pressure,
humidity, CO, NO2 and SO2) across a geographic area.

The system has two separate applications:

| Application | Directory | Role |
|-------------|-----------|------|
| **Web server** | [`server/`](server/README.md) | REST web service that stores registered sensors and their calibrated readings |
| **Sensor client** | [`client/`](client/README.md) | Emulated sensor. It registers with the server, exchanges readings with its nearest neighbour over gRPC, calibrates them and stores them on the server |

## Architecture

```
                 ┌──────────────────────────┐
                 │        Web server        │
                 │  Spring Boot + H2 (REST) │
                 └──────────────────────────┘
                   ▲          ▲           ▲
   register,       │          │           │      
   nearest         │  JSON    │   JSON    │   JSON
   neighbour,      │          │           │
   store reading   │          │           │
          ┌────────┴─┐   ┌────┴─────┐   ┌─┴────────┐
          │ Sensor 1 │◄─►│ Sensor 2 │◄─►│ Sensor 3 │
          └──────────┘   └──────────┘   └──────────┘
                     gRPC reading exchange
```

Two communication types are used:

- **REST (sensor ↔ server):** sensor registration, nearest-neighbour lookup and storing readings.
- **gRPC (sensor ↔ sensor):** a sensor asks its geographically nearest neighbour for that neighbour's current reading.
  Each sensor acts as a **gRPC server** for any number of other sensors at the same time and as a
  **gRPC client** to at most one sensor, it's nearest neighbour.

## Scenario

1. **Start the server.** It keeps the sensors and readings in an in-memory H2 database.
2. **Start a sensor.** It picks a random location (latitude in `[45.75, 45.85]`, longitude in
   `[15.87, 16]`) that stays the same for its whole lifetime. It also starts its own gRPC server.
3. **Registration.** The sensor sends its location and gRPC address (`ip:port`) to the server and gets
   back an id. If registration fails, the sensor stops.
4. **Nearest neighbour.** The sensor asks the server for its nearest neighbour. The server finds it
   with the Haversine formula. If one exists, the sensor opens a gRPC channel to it. The neighbour
   is looked up once and never changes afterwards.
5. **Processing loop (every 10 s):**
   1. The sensor generates its own reading by picking a row from `readings.csv` based on how many
      seconds it has been running.
   2. It requests the neighbour's current reading over gRPC.
   3. It **calibrates** the reading by averaging each parameter of the two readings. A missing or
      zero gas value is ignored, so the other sensor's value is used. If both are missing, the
      parameter stays `null`.
   4. It sends the calibrated reading to the server.

   If the sensor has no neighbour or the neighbour stops responding, it keeps working and stores
   its own uncalibrated readings.
6. The loop repeats until the user stops the sensor.

The first sensor started has no neighbour, so its readings are never calibrated. Every sensor
started later connects to the nearest sensor that was already registered.

## Running

Requirements: **JDK 25** (the Gradle wrapper is included, so Gradle does not need to be installed).

```bash
# 1. Server (port 8080)
cd server
./gradlew bootRun

# 2. Sensors: each one needs its own gRPC port
cd client
./gradlew bootRun                                # gRPC on port 8081 (default)
./gradlew bootRun --args='--sensor.port=8082'    # second sensor
./gradlew bootRun --args='--sensor.port=8083'    # third sensor
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

For details on each application, such as endpoints, configuration and internal structure, see
[`server/README.md`](server/README.md) and [`client/README.md`](client/README.md).

## Tech stack

- Java 25, Gradle
- Spring Boot 4 (Web MVC, Data JPA, Validation, RestClient)
- H2 in-memory database
- gRPC + Protocol Buffers
- Lombok, Jackson (JSON and CSV)
