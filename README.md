# Task Scheduling Service

A Spring Boot service that lets clients schedule a task for a future time. When the time comes, the service publishes the task to RocketMQ for downstream consumers and records the result in MySQL.

It uses a Redis sorted set as a delay queue, so due tasks are found with one cheap range query instead of repeatedly scanning the database.

I originally built this as a backend take-home assignment with a time budget of about three hours. This README describes what I built, the choices I made, and what I would change for production.

**Stack:** Java 21, Spring Boot 3.5, Spring Data JPA, MySQL 8, Redis 7, Apache RocketMQ 5, Docker Compose, JUnit 5, Mockito, Testcontainers

## How it works

```mermaid
flowchart LR
    C[Client] -->|POST /tasks| API[TaskController]
    API --> S[TaskService]
    S -->|save, status = pending| DB[(MySQL)]
    S -->|ZADD, score = executeAt| R[(Redis sorted set)]
    W[RedisDelayWorker<br/>every 5 s] -->|due tasks by score| R
    W -->|publish| MQ[[RocketMQ<br/>task-schedule-topic]]
    W -->|status = triggered| DB
    MQ --> K[TaskConsumer]
```

1. **Create.** `POST /tasks` checks that `executeAt` is in the future, saves the task in MySQL with status `pending`, and adds it to a Redis sorted set scored by its execution time in epoch milliseconds.
2. **Wait.** Tasks sit in Redis until they are due. Finding them is a single range query on the score (`0` to now), however many tasks are waiting.
3. **Trigger.** A scheduled worker runs every 5 seconds, takes the due tasks out of the sorted set, publishes each one to `task-schedule-topic`, and marks it `triggered` in MySQL.
4. **Consume.** An example consumer subscribes to the topic and logs each message. In a real system, this is where a downstream service would send the email or run the job.

A second scheduled job also checks MySQL for `pending` tasks whose time has passed. It acts as a fallback for tasks that never made it into Redis, for example if Redis was down when the task was created.

## API

| Method | Path | What it does |
|---|---|---|
| `POST` | `/tasks` | Schedule a task. Returns `400` if `executeAt` is in the past. |
| `GET` | `/tasks/{taskId}` | Get a task's status, payload and scheduled time. |
| `DELETE` | `/tasks/{taskId}` | Cancel a task by setting its status to `cancelled`. |
| `GET` | `/tasks?status=pending&page=0&size=10` | List pending tasks, paginated. |

Example request:

```bash
curl -X POST http://localhost:8080/tasks \
  -H 'Content-Type: application/json' \
  -d '{
    "taskId": "abc-123",
    "executeAt": "2026-12-31T09:00:00",
    "payload": {
      "type": "email",
      "target": "hello@example.com",
      "message": "This is a scheduled task!"
    }
  }'
```

More `curl` examples are in [HELP.md](HELP.md).

## Data model

Tasks are stored in one MySQL table (`tasks`, created by [`init.sql`](init.sql)):

| Column | Notes |
|---|---|
| `task_id` | Client-supplied ID, unique |
| `execute_at` | When the task should fire |
| `payload_type`, `payload_target`, `payload_message` | The task's payload |
| `status` | `pending`, then `triggered` or `cancelled` |
| `created_at` | When the task was scheduled |

## Running it locally

Requirements: Java 21, Docker.

```bash
# 1. Start MySQL, Redis and RocketMQ (name server, broker and console)
docker compose up -d

# 2. Create the topic: open http://localhost:8088, go to Topics, and create "task-schedule-topic"

# 3. Run the service
./mvnw spring-boot:run
```

If the app runs on your host machine and RocketMQ runs in Docker, set `brokerIP1` in [`broker.conf`](broker.conf) to your machine's local IP address so the client can reach the broker. [HELP.md](HELP.md) has the details.

## Tests

```bash
./mvnw test
```

Docker must be running for the integration test.

- **Unit tests** (JUnit 5 and Mockito) cover task creation, rejection of past execution times, lookups by ID, and the delay worker's empty-queue case.
- **An end-to-end integration test** starts real MySQL and Redis containers with Testcontainers. It schedules a task through the API a few seconds ahead and checks that the worker picks it up and marks it `triggered`.

## Design decisions

- **A Redis sorted set as the delay queue.** Scoring each task by its execution time turns "what's due?" into one range query, which keeps the load off MySQL as the number of tasks grows. MySQL stays the source of truth for task state.
- **A database poller as a fallback.** If adding a task to Redis fails, the task is still saved in MySQL as `pending`, so the fallback job still triggers it.
- **Validate early.** Requests with an execution time in the past are rejected with `400 Bad Request` before anything is stored.
- **Local time.** The service uses `Asia/Taipei` for both the app and the database, which made the take-home simpler to reason about and test.

## What I'd change for production

These are the things I'd fix with more time, in order of importance:

- **Check status before publishing.** The worker should re-read the task from MySQL and skip it unless it is still `pending`. That way a cancellation always wins, even if the task is already in the Redis queue.
- **Make triggering exactly-once.** Today the Redis worker and the database fallback can both pick up the same task. I'd claim each task with an atomic status update (`UPDATE ... SET status = 'triggered' WHERE status = 'pending'`) and only publish when that update succeeds, and include the task ID as a message key so consumers can skip duplicates.
- **Claim due tasks atomically in Redis.** Reading and removing due tasks are two separate steps, so two instances of the service could take the same task. A Lua script or `ZPOPMIN` would make the claim atomic.
- **Store times in UTC.** I'd store and compare instants in UTC and convert only at the API edge, instead of hardcoding the `+08:00` offset.
- **Clearer API responses.** Return `404` for unknown task IDs, `409` when cancelling a task that has already been triggered, and `201 Created` with a `Location` header when a task is created.
- **Production hygiene.** Serialize messages with Jackson instead of string formatting, use structured logging instead of `System.out`, read RocketMQ settings from configuration, add retries with a dead-letter topic for failed publishes, and expose metrics such as queue depth and trigger latency.

## License

[GPL-3.0](LICENSE)
