package com.example.demo.service;

import com.example.demo.model.Task;
import com.example.demo.repository.TaskRepository;
import com.example.demo.mq.TaskProducer;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskSchedulerService {
    private final TaskRepository taskRepository;
    private final TaskProducer taskProducer;

    @Scheduled(fixedRate = 5000)
    public void checkDueTasks() {
        List<Task> dueTasks = taskRepository.findByStatusAndExecuteAtBefore("pending", LocalDateTime.now());
        for (Task task : dueTasks) {
            try {
                taskProducer.sendTask(task);
                task.setStatus("triggered");
                taskRepository.save(task);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
