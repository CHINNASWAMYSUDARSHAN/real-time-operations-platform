# System Architecture – Real-Time Operations Platform

![System Architecture Diagram](./architecture-diagram.png)

## 1. Project Overview

The Real-Time Operations Platform is designed to monitor devices, receive events, evaluate configurable rules, generate incidents, and display live operational information through a React dashboard.

The application consists of three main components:

- **Backend:** Spring Boot REST APIs, event processing, rule evaluation, incident management, and WebSocket communication.
- **Frontend:** React dashboard for monitoring devices, events, incidents, and statistics.
- **Device Simulator:** Java-based simulator for generating device events and testing normal operation, duplicate delivery, and offline buffering.

MySQL is used for persistent data storage.

## 2. Technology Stack

| Component | Technology |
|---|---|
| Backend | Java, Spring Boot |
| Frontend | React, JavaScript, Vite |
| Database | MySQL |
| Real-time communication | WebSocket |
| API communication | REST API |
| Device Simulator | Java, Maven |
| Development tools | Eclipse IDE, VS Code, MySQL Workbench |

## 3. Main Components

### 3.1 Device Simulator

The Java Device Simulator generates sample events for registered devices.

It supports:

- Sending normal temperature readings.
- Sending high-temperature readings.
- Simulating duplicate event delivery.
- Buffering events while disconnected.
- Replaying buffered events after reconnection.

The simulator uses HTTP REST APIs to communicate with the backend.

### 3.2 Spring Boot Backend

The backend handles the application's main business logic.

Its responsibilities include:

- Receiving device events through REST APIs.
- Validating incoming event data.
- Detecting duplicate events.
- Saving accepted events in MySQL.
- Evaluating configured rules.
- Creating and managing incidents.
- Broadcasting updates to connected dashboard clients through WebSocket.

### 3.3 MySQL Database

MySQL stores the application's persistent information.

Main data includes:

- Devices
- Events
- Rules
- Incidents

### 3.4 React Dashboard

The React dashboard provides an operational view of the system.

It displays:

- Device online/offline status.
- Recent incoming events.
- Active and resolved incidents.
- Incident acknowledgement and resolution actions.
- Operational statistics.

The dashboard receives real-time updates through WebSocket and also supports REST polling as a fallback.

## 4. Event Processing Flow

1. The device simulator generates an event.
2. The event is sent to the backend through a REST API.
3. The backend validates the incoming event.
4. Duplicate event detection is performed.
5. New valid events are stored in MySQL.
6. The backend evaluates configured rules.
7. If a rule matches, an incident is created.
8. Event and incident updates are broadcast to the React dashboard through WebSocket.
9. The dashboard displays the latest operational information.

## 5. Rule Evaluation and Incident Management

The platform supports configurable event rules.

For example:

- Temperature threshold rule: creates an incident when the temperature exceeds the configured threshold.
- Event-type matching: evaluates events based on their configured type.

When a rule matches, the backend creates an incident containing relevant event information.

Incidents can be:

- Open
- Acknowledged
- Resolved

The dashboard allows users to acknowledge and resolve incidents.

## 6. Reliability and Failure Handling

### Duplicate Events

The backend checks event identifiers to detect duplicate submissions. Duplicate events are ignored instead of being processed again.

### Offline Devices

The simulator stores generated events locally while disconnected. Once connectivity is restored, buffered events are replayed to the backend.

### Delayed Events

The backend processes events when they are received. Event timestamps are retained as part of the event information.

### Dashboard Connectivity

WebSocket is used for real-time updates. REST polling provides a fallback when WebSocket updates are unavailable.

### Backend Restart

Application data is stored in MySQL, so persisted devices, events, rules, and incidents remain available after a backend restart.

## 7. API Overview

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/devices` | Register a device |
| GET | `/api/devices` | Retrieve devices |
| POST | `/api/events` | Submit a device event |
| GET | `/api/events` | Retrieve events |
| GET | `/api/rules` | Retrieve configured rules |
| POST | `/api/rules` | Create a rule |
| GET | `/api/incidents` | Retrieve incidents |
| PATCH | `/api/incidents/{id}/acknowledge` | Acknowledge an incident |
| PATCH | `/api/incidents/{id}/resolve` | Resolve an incident |
| GET | `/api/stats` | Retrieve dashboard statistics |
| GET | `/api/health` | Check application health |

WebSocket endpoint:

`/ws/updates`

## 8. Current Limitations

The current implementation is a working prototype. Some production-level capabilities are not yet implemented.

- No external notification provider integration.
- No durable asynchronous retry queue for failed event processing.
- No authentication or authorization for production use.
- No production-grade device credential management.
- Offline detection and timeout configuration can be improved.
- Additional automated integration and failure-recovery tests are required.

## 9. Future Improvements

- Add authentication and role-based access control.
- Introduce a durable message queue for reliable event processing.
- Integrate email, SMS, or push notifications.
- Add configurable device heartbeat and offline detection rules.
- Improve monitoring, logging, and alerting.
- Add automated integration and load testing.
- Deploy the application using Docker and cloud infrastructure.

## 10. Design Approach

The application uses a simple layered architecture to separate event ingestion, business logic, database persistence, and dashboard presentation.

The implementation prioritizes clear event processing, duplicate detection, incident tracking, real-time dashboard updates, and a simulator for testing device connectivity scenarios.

The architecture is intentionally kept simple for the current assignment while leaving room for future scalability and reliability improvements.