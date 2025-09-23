package com.example.demo.service;

import com.example.demo.dto.TaskRequest;
import com.example.demo.model.Task;
import com.example.demo.repository.TaskRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class TaskService {
    private final TaskRepository taskRepository;

    public TaskService(TaskRepository taskRepository) {
        this.taskRepository = taskRepository;
    }

    public Task createTask(TaskRequest request) {
        if (request.getExecuteAt().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("executeAt must be a future time");
        }

        Task task = Task.builder()
                .taskId(request.getTaskId())
                .executeAt(request.getExecuteAt())
                .payloadType(request.getPayload().getType())
                .payloadTarget(request.getPayload().getTarget())
                .payloadMessage(request.getPayload().getMessage())
                .status("pending")
                .createdAt(LocalDateTime.now())
                .build();

        return taskRepository.save(task);
    }

    public Optional<Task> getTaskByTaskId(String taskId) {
        return taskRepository.findByTaskId(taskId);
    }

    public boolean cancelTask(String taskId) {
        Optional<Task> taskOpt = taskRepository.findByTaskId(taskId);
        if (taskOpt.isPresent()) {
            Task task = taskOpt.get();
            task.setStatus("cancelled");
            taskRepository.save(task);
            return true;
        }
        return false;
    }

    public Page<Task> getPendingTasks(Pageable pageable) {
        return taskRepository.findByStatus("pending", pageable);
    }
}
