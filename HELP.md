# Setup

## Create Topic in Console for rocketMQ
1. Open http://localhost:8088.
2. Go to Topics → Create. Fill in: Topic Name: task-schedule-topic
3. Leave the rest as default.
4. Save → refresh → you’ll see task-schedule-topic listed.

## Broker configuration
To be able to use local Spring Boot with rocketmq that lives in docker in broker.conf add local ip address to the field `brokerIP1`

## curl Examples

### POST tasks
```shell
curl --request POST \
  --url http://localhost:8080/tasks \
  --header 'content-type: application/json' \
  --data '{
  "taskId": "abc-127",
  "executeAt": "2025-09-23T16:55:00",
  "payload": {
    "type": "email",
    "target": "hello@example.com",
    "message": "This is a scheduled task!"
  }
}'
```

### GET task by ID
```shell
curl --request GET \
  --url http://localhost:8080/tasks/abc-127
```

### DELETE (cancel) task by ID
```shell
curl --request DELETE \
  --url http://localhost:8080/tasks/abc-127
```

### GET all pending tasks with pagination
```shell
curl --request GET \
  --url 'http://localhost:8080/tasks?status=pending&page=0&size=5'
```