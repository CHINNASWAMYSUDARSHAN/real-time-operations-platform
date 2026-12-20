# Appscrip – Real-Time Operations Platform

A starter implementation for the Appscrip Forward Deployed Engineer assignment.

## Technology

- Java 17, Spring Boot 3.4.2, Spring Data JPA
- MySQL
- React + Vite
- Native WebSocket endpoint
- Java device simulator

## Prerequisites

Install Java JDK 17+, Maven, Node.js LTS, and MySQL Server.

Verify the installations using:

```bash
java -version
mvn -version
node -v
npm -v
```

## 1. Configure MySQL

Start MySQL.

Open `backend/src/main/resources/application.properties` and configure your MySQL username and password.

The database `appscrip_ops` is created automatically if the configured application settings enable database creation.

**Important:** Do not commit real database passwords or secrets to GitHub.

## 2. Start Backend

Open a terminal in the `backend` folder and run:

```bash
mvn spring-boot:run
```

Backend URL:

`http://localhost:8080`

Health check:

`http://localhost:8080/api/health`

## 3. Start Frontend

Open another terminal in the `frontend` folder and run:

```bash
npm install
npm run dev
```

Open the URL printed by Vite, normally:

`http://localhost:5173`

## 4. Run Device Simulator

Open another terminal in the `simulator` folder and run:

```bash
mvn compile
mvn exec:java -Dexec.mainClass=com.appscrip.simulator.DeviceSimulator
```

If Maven says the exec plugin is unavailable, use:

```bash
mvn org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=com.appscrip.simulator.DeviceSimulator
```

Choose option 2 to send a high-temperature event.

Choose option 3 to simulate offline buffering and replay.

## Important First-Run Sequence

1. Start MySQL.
2. Start the backend.
3. Open the frontend.
4. Add a device in the dashboard or start the simulator (it registers `DEVICE_101`).
5. Create a temperature rule named `High temperature` with threshold `50`.
6. Start the simulator and choose option 2.
7. An incident should appear on the dashboard.
8. Acknowledge and resolve the incident.

## API Quick Reference

- `POST /api/devices` – Register device.

  Example JSON:

  ```json
  {
    "deviceId": "DEVICE_101",
    "name": "Sensor 101",
    "location": "Bengaluru"
  }
  ```

- `GET /api/devices` – List devices.
- `POST /api/events` – Submit an event.

  Example JSON:

  ```json
  {
    "eventId": "e-1",
    "deviceId": "DEVICE_101",
    "eventType": "TEMPERATURE",
    "timestamp": "2026-12-20T10:00:00",
    "payload": {
      "temperature": 85
    }
  }
  ```

- `GET /api/events` – List events.
- `GET /api/rules` – List rules.
- `POST /api/rules` – Create rule.
- `GET /api/incidents` – List incidents.
- `PATCH /api/incidents/{id}/acknowledge` – Acknowledge incident.
- `PATCH /api/incidents/{id}/resolve` – Resolve incident.
- `GET /api/stats` – Dashboard statistics.
- `GET /api/health` – Health check.

## WebSocket

WebSocket endpoint:

`ws://localhost:8080/ws/updates`

The WebSocket connection broadcasts real-time event and incident updates to the React dashboard.

The dashboard also uses periodic API polling as a fallback if WebSocket updates are interrupted.

## Architecture and Implementation Notes

The application follows this event-processing flow:

Device Simulator → REST Event Ingestion → Validation and Duplicate Check → MySQL Persistence → Enabled Rule Evaluation → Incident Creation → WebSocket Broadcast → React Dashboard.

### Device Event Processing

- Events are received through REST APIs.
- Duplicate event IDs are checked before processing.
- A database unique constraint provides additional protection against duplicate event insertion.
- Device last-seen status advances only for a newer event timestamp, so delayed buffered messages do not move the last-seen time backwards.
- Enabled rules are evaluated against incoming events.
- Repeated matching readings do not create another active incident for the same device and rule.
- Incident updates are broadcast to connected dashboard clients.

### Offline Buffering and Reconnection

- The simulator stores events in a local JSON Lines buffer when disconnected.
- Buffered events are replayed after reconnection.
- Duplicate detection helps prevent repeated event processing during replay.

## Reliability and Failure Handling

The implementation includes:

- Duplicate event detection.
- Database-level uniqueness for event IDs.
- Offline event buffering in the simulator.
- Event replay after reconnection.
- Prevention of last-seen timestamp regression for delayed events.
- Active incident deduplication for the same device and rule.
- WebSocket updates with periodic polling fallback.
- Basic application health endpoint.

## Current Prototype Limitations

The following limitations are acknowledged:

- Offline detection uses a fixed two-minute timeout; configurable offline rules are not yet evaluated.
- Notification delivery is represented by logs and incident visibility; no external email/SMS provider is connected.
- Event persistence and rule evaluation run synchronously in the API request; a production deployment should use a durable queue/outbox and worker retry strategy.
- Authentication, authorization, rate limiting, device credentials, TLS, pagination, and production secrets management are not implemented.
- The current event value extraction takes the first numeric payload value; a production version should configure the payload field per rule.
- The device simulator is a local demonstration, not production device firmware.

## Deployment and Scaling Notes

For production deployment:

- Deploy the React static build behind a CDN or reverse proxy.
- Run multiple stateless Spring Boot instances.
- Use managed MySQL with backups.
- Add a durable message broker such as RabbitMQ or Kafka between ingestion and workers.
- Use an outbox or durable queue for reliable retries.
- Implement idempotency keys for event processing.
- Add centralized logs and metrics.
- Configure health probes, TLS, device authentication, and secrets management.
- Scale ingestion and processing workers independently.

## Automated Tests

Run backend tests using:

```bash
mvn test
```

Additional integration tests should cover:

- Duplicate event IDs.
- Malformed payloads.
- Rule threshold boundaries.
- Active incident deduplication.
- Delayed event timestamps.
- Device offline transitions.

## Manual Testing Results

The following scenarios were manually tested successfully:

| Test Scenario | Result |
|---|---|
| Device registration | PASS |
| Normal event ingestion | PASS |
| High-temperature incident creation | PASS |
| Duplicate event detection | PASS |
| Offline event buffering | PASS |
| Buffered event replay after reconnection | PASS |
| Incident acknowledgement and resolution | PASS |
| Real-time WebSocket dashboard updates | PASS |
| Dashboard polling fallback | PASS |

## Future Improvements

- Configurable device offline detection rules.
- Durable asynchronous event processing and retry mechanisms.
- External notification integration.
- Expanded automated test coverage.
- Production-grade authentication and deployment configuration.