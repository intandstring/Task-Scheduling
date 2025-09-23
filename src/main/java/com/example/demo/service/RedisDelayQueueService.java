package com.example.demo.service;

import com.example.demo.model.Task;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.ZoneOffset;
import java.util.Set;

@Service
public class RedisDelayQueueService {

    private static final String TASK_DELAY_QUEUE = "task_delay_queue";
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public RedisDelayQueueService(StringRedisTemplate redisTemplate, ObjectMapper objectMapper) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public void addTask(Task task) throws Exception {
        long score = task.getExecuteAt().toInstant(ZoneOffset.of("+08:00")).toEpochMilli();
        String json = objectMapper.writeValueAsString(task);
        redisTemplate.opsForZSet().add(TASK_DELAY_QUEUE, json, score);
    }

    public Set<String> pollDueTasks() {
        long now = System.currentTimeMillis();
        Set<String> due = redisTemplate.opsForZSet()
                .rangeByScore(TASK_DELAY_QUEUE, 0, now);
        if (due != null) {
            due.forEach(json -> redisTemplate.opsForZSet().remove(TASK_DELAY_QUEUE, json));
        }
        return due;
    }
}
