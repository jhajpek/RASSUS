# Web Server

A Spring Boot REST web service that stores the registered sensors and their calibrated readings.
It is part of the [Sensor Data Processing](../README.md) system. The other part is the
[sensor client](../client/README.md).

Its job is to:

- register sensors and give each one an id
- find a sensor's geographically nearest neighbour
- store and return the readings each sensor sends

All communication uses JSON over HTTP. The data lives in an **in-memory H2 database**, so it is lost
when the server restarts.

## REST API

Base URL: `http://localhost:8080/api`

| Method | Path | Description | Success | Other responses |
|--------|------|-------------|---------|-----------------|
| `POST` | `/sensors` | Register a new sensor | `201 Created` + `Location` header | `400` invalid body, `409` sensor with same `ip:port` already exists |
| `GET` | `/sensors` | List all sensors | `200 OK` | |
| `GET` | `/sensors/{id}` | Get one sensor | `200 OK` | `204` sensor does not exist |
| `GET` | `/sensors/{id}/nearest-neighbour` | Get the geographically nearest sensor | `200 OK` | `204` sensor does not exist or has no neighbour |
| `POST` | `/sensors/{sensorId}/readings` | Store a reading for a sensor | `201 Created` + `Location` header | `204` sensor does not exist, `400` invalid body |
| `GET` | `/sensors/{sensorId}/readings` | List all readings of a sensor (ordered by id) | `200 OK` | `204` sensor does not exist |
| `GET` | `/sensors/{sensorId}/readings/{id}` | Get one reading of a sensor | `200 OK` | `204` sensor or reading does not exist |

The assignment requires `204 No Content` when a resource does not exist, not `404`. A `404` would
mean the endpoint itself does not exist.

### Examples

**Register a sensor:** `POST /api/sensors`

```json
{
  "latitude": 45.75,
  "longitude": 15.87,
  "ip": "127.0.0.1",
  "port": 8081
}
```

Response `201 Created`, `Location: http://localhost:8080/api/sensors/1`

```json
{ "id": 1, "latitude": 45.75, "longitude": 15.87, "ip": "127.0.0.1", "port": 8081 }
```

**Nearest neighbour:** `GET /api/sensors/1/nearest-neighbour`, response `200 OK`

```json
{ "latitude": 45.76, "longitude": 15.88, "ip": "127.0.0.1", "port": 8082 }
```

**Store a reading:** `POST /api/sensors/1/readings`

```json
{
  "temperature": 25.5,
  "pressure": 1000.0,
  "humidity": 45.0,
  "co": 120.0,
  "no2": 480.0,
  "so2": null
}
```

Response `201 Created`, `Location: http://localhost:8080/api/sensors/1/readings/1`. Gas values that
are `null` are left out of the response body.

### Validation

| Field | Rule |
|-------|------|
| `latitude` | required, `[-90, 90]` |
| `longitude` | required, `[-180, 180]` |
| `ip` | required, `localhost` or a valid IPv4 address |
| `port` | required, `[1, 65535]` |
| `temperature` | required |
| `pressure` | required, positive |
| `humidity` | required, `[0, 100]` |
| `co`, `no2`, `so2` | optional, positive if present |

## Nearest neighbour

The server compares the sensor with every other registered sensor and returns the one at the
smallest **Haversine** distance. See `util/GeographyUtils`. If the sensor is
the only one registered, the response is `204 No Content`.

## Error handling

`GlobalExceptionHandler` (`@RestControllerAdvice`, extends `ResponseEntityExceptionHandler`) maps
exceptions to status codes:

| Exception | Status |
|-----------|--------|
| `ResourceNotFoundException` (`SensorNotFoundException`, `ReadingNotFoundException`) | `204 No Content` |
| Spring MVC exceptions, e.g. failed `@Valid` or malformed JSON | `400 Bad Request` etc. |
| `ConstraintViolationException` | `400 Bad Request` |
| `DataIntegrityViolationException` (duplicate `ip:port`) | `409 Conflict` |
| any other `Exception` | `500 Internal Server Error` |

## Project structure

```
src/main/java/hr/fer/tel/rassus/server
├── controller/   SensorController, ReadingController, GlobalExceptionHandler
├── dto/          Request (*DataDto) and response (*Dto) records
├── entity/       JPA entities Sensor and Reading (many readings → one sensor)
├── exception/    ResourceNotFoundException hierarchy
├── mapper/       Entity ↔ DTO mapping
├── repository/   Spring Data JPA repositories
├── service/      SensorService (registration, nearest neighbour), ReadingService
└── util/         GeographyUtils (Haversine distance)
```

Request flow: **controller → service → repository → H2**. Controllers only work with DTOs, never
with entities.

## Configuration

`src/main/resources/application.yml`:

| Property | Value |
|----------|-------|
| `server.port` | `8080` |
| `spring.datasource.url` | `jdbc:h2:mem:testdb` (user `sa`, empty password) |
| `spring.h2.console.enabled` | `true` |
| `spring.jpa.hibernate.ddl-auto` | `update` |

While the server is running, the H2 console is available at `http://localhost:8080/h2-console`.

## Running and testing

```bash
./gradlew bootRun   # resetGenerationStartTime the server
./gradlew test      # run the tests
```

Tests in `src/test`:

- `controller/`: web layer tests (status codes, JSON, validation)
- `service/`: unit tests for the business logic
- `repository/`: JPA repository tests
- `integration/`: end-to-end tests through the whole stack
