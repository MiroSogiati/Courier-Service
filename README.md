# Courier Service

[![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring Security](https://img.shields.io/badge/Spring_Security-HTTP_Basic-6DB33F?logo=springsecurity&logoColor=white)](https://spring.io/projects/spring-security)
[![Spring Data JPA](https://img.shields.io/badge/Spring_Data-JPA-6DB33F?logo=spring&logoColor=white)](https://spring.io/projects/spring-data-jpa)
[![H2 Database](https://img.shields.io/badge/H2-Database-09476B)](https://www.h2database.com/)
[![OpenAPI](https://img.shields.io/badge/OpenAPI-Swagger_UI-85EA2D?logo=swagger&logoColor=black)](https://swagger.io/tools/swagger-ui/)
[![Maven](https://img.shields.io/badge/Maven-Wrapper-C71A36?logo=apachemaven&logoColor=white)](https://maven.apache.org/)

A standalone REST microservice that simulates courier dispatch and delivery tracking for the Foodie project. It exposes a versioned API, stores delivery records with Spring Data JPA, and sends a callback to the Foodie application when a delivery is completed.

## Features

- Create and track deliveries through a JSON REST API.
- Protect delivery endpoints with stateless HTTP Basic authentication.
- Enforce valid delivery status transitions.
- Support cancellation or failure from eligible states.
- Make delivery creation idempotent with a caller-provided key.
- Publish the API contract through OpenAPI and Swagger UI.
- Send completion callbacks with connection and response timeouts.
- Expose a health check through Spring Boot Actuator.

## Requirements

- Java 21
- Maven, or the included Maven Wrapper

## Configuration

Copy `.env.example` to `.env` and replace the example values with local credentials:

```text
COURIER_API_USERNAME=courier-client
COURIER_API_PASSWORD=replace-with-a-strong-password
```

The application imports `.env` at startup. The `.env` file is ignored by Git; do not commit real credentials.

Each delivery request includes a `callbackUrl`. Set it to the actual callback endpoint exposed by the Foodie application and make sure it is reachable from the Courier Service process.

## Run locally

From the project directory, start the service in PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

The service listens on port `8082` by default.

## API documentation

Open Swagger UI at [http://localhost:8082/swagger-ui/index.html](http://localhost:8082/swagger-ui/index.html). Select **Authorize** and enter the username and password from `.env` before trying the protected endpoints.

The grouped OpenAPI document is available at:

```text
http://localhost:8082/v3/api-docs/courier-api
```

The health endpoint is public:

```text
GET http://localhost:8082/actuator/health
```

## Delivery API

All `/api/v1/deliveries/**` endpoints require HTTP Basic credentials.

| Method | Path | Purpose | Success response |
| --- | --- | --- | --- |
| `POST` | `/api/v1/deliveries` | Create a delivery, or replay an identical idempotent request | `201 Created` |
| `GET` | `/api/v1/deliveries/{trackingId}` | Retrieve a delivery | `200 OK` |
| `PATCH` | `/api/v1/deliveries/{trackingId}/status` | Move a delivery to an allowed next status | `200 OK` |
| `POST` | `/api/v1/deliveries/{trackingId}/deliver` | Mark an in-transit delivery as delivered and send its callback | `200 OK` |

### Create a delivery

The `idempotencyKey` must contain 6–128 characters. Reusing the same key with the same request returns the existing delivery. Reusing it with different request data returns `409 Conflict`.

```json
{
  "orderId": 123,
  "pickupAddress": "Restaurant address",
  "deliveryAddress": "Customer address",
  "customerPhone": "+306900000000",
  "callbackUrl": "http://localhost:8080/api/v1/courier/callback",
  "idempotencyKey": "foodie-order-123"
}
```

`orderId` must be positive. Pickup address, delivery address, callback URL, and idempotency key are required. The callback URL must be valid; `customerPhone` is optional.

### Update delivery status

Send the target status as a JSON string, for example:

```json
"ASSIGNED"
```

Allowed transitions:

| Current status | Allowed next statuses |
| --- | --- |
| `PENDING` | `ASSIGNED`, `CANCELLED`, `FAILED` |
| `ASSIGNED` | `PICKED_UP`, `CANCELLED`, `FAILED` |
| `PICKED_UP` | `IN_TRANSIT`, `FAILED` |
| `IN_TRANSIT` | `DELIVERED`, `FAILED` |
| `DELIVERED`, `CANCELLED`, `FAILED` | None (terminal states) |

The `/deliver` action is valid only when the delivery is `IN_TRANSIT`.

### Responses and errors

- `400 Bad Request` — invalid JSON or request validation failed.
- `401 Unauthorized` — credentials are missing or invalid.
- `404 Not Found` — the tracking ID does not exist.
- `409 Conflict` — an invalid status transition or an idempotency key reused with different request data.

## Persistence and callbacks

The default database is an in-memory H2 database configured with `create-drop`. It is intended for local development and demonstrations; delivery records are lost when the service stops.

When a delivery becomes `DELIVERED`, the service sends a synchronous JSON `POST` to its `callbackUrl`. The callback client uses a 2-second connection timeout and a 3-second response timeout. Callback failures are logged and do not roll back the delivery status. Automatic callback retries are not implemented.

## Run tests

Run the automated test suite from the project directory:

```powershell
.\mvnw.cmd test
```

The tests cover authentication, delivery creation and retrieval, status transitions, not-found handling, and idempotency behavior.

## Deployment note

HTTP Basic credentials should be sent over HTTPS outside local development. Configure the Foodie callback URL so it resolves from the Courier Service host or container.
