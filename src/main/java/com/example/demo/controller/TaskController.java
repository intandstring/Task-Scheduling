package com.example.demo.controller;

import com.example.demo.dto.TaskRequest;
import com.example.demo.model.Task;
import com.example.demo.service.TaskService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/tasks")
public class TaskController {
    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // 1. Create task
    @PostMapping
    public Task createTask(@RequestBody TaskRequest taskRequest) {
        return taskService.createTask(taskRequest);
    }

    // 2. Get task by ID
    @GetMapping("/{taskId}")
    public Optional<Task> getTaskById(@PathVariable String taskId) {
        return taskService.getTaskByTaskId(taskId);
    }

    // 3. Cancel task
    @DeleteMapping("/{taskId}")
    public String cancelTask(@PathVariable String taskId) {
        boolean cancelled = taskService.cancelTask(taskId);
        return cancelled ? "Task cancelled" : "Task not found";
    }

    // 4. List pending tasks with pagination
    @GetMapping
    public Page<Task> getPendingTasks(
            @RequestParam(defaultValue = "pending") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        if (!"pending".equalsIgnoreCase(status)) {
            throw new IllegalArgumentException("Only pending tasks can be listed here");
        }
        return taskService.getPendingTasks(PageRequest.of(page, size));
    }
}
