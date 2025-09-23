package com.example.demo.service;

import com.example.demo.mq.TaskProducer;
import com.example.demo.repository.TaskRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.mockito.Mockito.*;

class RedisDelayWorkerTest {

    private RedisDelayQueueService redisDelayQueueService;
    private TaskProducer producer;
    private TaskRepository taskRepository;
    private ObjectMapper objectMapper;
    private RedisDelayWorker worker;

    @BeforeEach
    void setUp() {
        redisDelayQueueService = mock(RedisDelayQueueService.class);
        producer = mock(TaskProducer.class);
        taskRepository = mock(TaskRepository.class);
        objectMapper = new ObjectMapper();
        worker = new RedisDelayWorker(redisDelayQueueService, producer, taskRepository, objectMapper);
    }

    @Test
    void processDueTasks_ShouldDoNothing_WhenNoDueTasks() throws Exception {
        // Arrange
        when(redisDelayQueueService.pollDueTasks()).thenReturn(Set.of());

        // Act
        worker.processDueTasks();

        // Assert
        verifyNoInteractions(producer);
        verifyNoInteractions(taskRepository);
    }
}
