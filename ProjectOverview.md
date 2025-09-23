# Project Overview
This project is a Spring Boot application that allows clients to schedule tasks via REST APIs and ensures those tasks are triggered at the correct time, reliably processed, and tracked in a persistent database. 
It integrates multiple components:
- Spring Boot REST API for task management.
- MySQL for persistent task storage.
- Redis as a delay queue for efficient scheduling.
- RocketMQ as the message broker to publish tasks when due.

## Core Features

### REST Endpoints
- POST /tasks → Create new tasks (validate executeAt must be in the future). 
- GET /tasks/{taskId} → Retrieve a task’s details. 
- DELETE /tasks/{taskId} → Cancel a task (set status cancelled). 
- GET /tasks?status=pending → List tasks by status with pagination.

### Persistence Layer
Tasks stored in MySQL with taskId, executeAt, payload fields, createdAt, and status.
Status transitions: pending → triggered or cancelled.

### Scheduling Flow
- Tasks inserted into both MySQL and Redis (ZSET). 
- A RedisDelayWorker polls due tasks and:
- Publishes them to RocketMQ (task-schedule-topic). 
- Updates the task status in MySQL to triggered.

### Message Publishing
- RocketMQ Producer sends task payloads to task-schedule-topic.
- Consumer (example implemented) processes tasks and can update DB. 

### Integration Testing
Used Testcontainers for MySQL + Redis. Verified full flow: POST /tasks → Redis → Worker → DB updated to triggered.

## Key Decisions
- Lombok used for reducing boilerplate in models and DTOs.
- Validation: executeAt must be in the future → reject invalid API requests early. 
- Time Zones: Moved from UTC-only handling to local time (LocalDateTime) for easier reasoning and consistency between DB and app. 
- RocketMQ Setup: Settled on configuring broker IPs carefully to allow both host (Spring Boot app on Mac) and containers (console in Docker) to work. Chose manual topic creation for reliability. 
- Redis Delay Queue: Introduced as a primary delay buffer over DB polling for better performance and scalability.

### Testing Strategy:
- Unit tests for service and worker logic (Mockito-based). 
- Integration test with Testcontainers to simulate Redis + MySQL and validate the end-to-end flow.

## Final Architecture in One Sentence
A Spring Boot task scheduling service where tasks are stored in MySQL, buffered in Redis until due, and then published to RocketMQ for processing, with full test coverage via unit + integration tests.