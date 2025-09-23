package com.example.demo.service;

import com.example.demo.dto.TaskRequest;
import com.example.demo.dto.TaskRequest.Payload;
import com.example.demo.model.Task;
import com.example.demo.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TaskServiceTest {

    private TaskRepository taskRepository;
    private RedisDelayQueueService redisDelayQueueService;
    private TaskService taskService;

    @BeforeEach
    void setUp() {
        taskRepository = mock(TaskRepository.class);
        redisDelayQueueService = mock(RedisDelayQueueService.class);
        taskService = new TaskService(taskRepository, redisDelayQueueService);
    }

    @Test
    void createTask_ShouldSaveAndEnqueue_WhenExecuteAtIsFuture() throws Exception {
        // Arrange
        TaskRequest request = new TaskRequest();
        request.setTaskId("abc-123");
        request.setExecuteAt(LocalDateTime.now().plusMinutes(5));
        request.setPayload(new Payload("email", "hello@example.com", "test msg"));

        ArgumentCaptor<Task> taskCaptor = ArgumentCaptor.forClass(Task.class);

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0)); // echo saved task

        // Act
        Task result = taskService.createTask(request);

        // Assert
        verify(taskRepository, times(1)).save(taskCaptor.capture());
        verify(redisDelayQueueService, times(1)).addTask(any(Task.class));

        Task savedTask = taskCaptor.getValue();
        assertEquals("abc-123", savedTask.getTaskId());
        assertEquals("pending", savedTask.getStatus());
        assertNotNull(savedTask.getCreatedAt());
        assertEquals("email", savedTask.getPayloadType());

        assertNotNull(result);
    }

    @Test
    void createTask_ShouldThrow_WhenExecuteAtIsPast() {
        // Arrange
        TaskRequest request = new TaskRequest();
        request.setTaskId("abc-124");
        request.setExecuteAt(LocalDateTime.now().minusMinutes(1));
        request.setPayload(new Payload("email", "hello@example.com", "expired msg"));

        // Act + Assert
        assertThrows(IllegalArgumentException.class,
                () -> taskService.createTask(request));

        verifyNoInteractions(taskRepository);
        verifyNoInteractions(redisDelayQueueService);
    }

    @Test
    void getTaskByTaskId_ShouldReturnTask_WhenExists() {
        Task task = Task.builder().taskId("abc-125").status("pending").build();
        when(taskRepository.findByTaskId("abc-125")).thenReturn(Optional.of(task));

        Optional<Task> result = taskService.getTaskByTaskId("abc-125");

        assertTrue(result.isPresent());
        assertEquals("abc-125", result.get().getTaskId());
    }
}
