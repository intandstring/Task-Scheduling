package com.example.demo.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "tasks")
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_id", unique = true, nullable = false)
    private String taskId;

    @Column(name = "execute_at", nullable = false)
    private LocalDateTime executeAt;

    @Column(name = "payload_type", nullable = false)
    private String payloadType;

    @Column(name = "payload_target")
    private String payloadTarget;

    @Column(name = "payload_message", columnDefinition = "TEXT")
    private String payloadMessage;

    @Column(nullable = false)
    private String status = "pending";  // default

    @Column(name = "created_at", nullable = false, updatable = false,
            columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt;

}
