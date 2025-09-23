package com.example.demo.service;

import com.example.demo.model.Task;
import com.example.demo.mq.TaskProducer;
import com.example.demo.repository.TaskRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class RedisDelayWorker {

    private final RedisDelayQueueService delayQueueService;
    private final TaskProducer producer;
    private final TaskRepository taskRepository;
    private final ObjectMapper objectMapper;

    public RedisDelayWorker(RedisDelayQueueService delayQueueService,
                            TaskProducer producer,
                            TaskRepository taskRepository,
                            ObjectMapper objectMapper) {
        this.delayQueueService = delayQueueService;
        this.producer = producer;
        this.taskRepository = taskRepository;
        this.objectMapper = objectMapper;
    }

    @Scheduled(fixedRate = 5000)
    public void processDueTasks() throws Exception {
        Set<String> due = delayQueueService.pollDueTasks();
        if (due != null) {
            for (String json : due) {
                Task task = objectMapper.readValue(json, Task.class);
                producer.sendTask(task);
                task.setStatus("triggered");
                taskRepository.save(task);
                System.out.println("✅ Task " + task.getTaskId() + " triggered via Redis delay queue");
            }
        }
    }
}
