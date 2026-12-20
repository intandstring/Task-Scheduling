package com.example.demo.integration;

import com.example.demo.model.Task;
import com.example.demo.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterAll;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import com.redis.testcontainers.RedisContainer;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TaskIntegrationTest {

    private static final MySQLContainer<?> mysql =
            new MySQLContainer<>("mysql:8.0")
                    .withDatabaseName("taskdb")
                    .withUsername("taskuser")
                    .withPassword("taskpass");

    private static final RedisContainer redis =
            new RedisContainer("redis:7.2"); // provided by com.redis:testcontainers-redis

    static {
        mysql.start();
        redis.start();
    }

    // Scoped to this test's context. System.setProperty leaked the container URLs into
    // every later test class, which then failed once @AfterAll had stopped the containers.
    @DynamicPropertySource
    static void containerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.redis.host", redis::getHost);
        registry.add("spring.redis.port", () -> String.valueOf(redis.getFirstMappedPort()));
    }

    @AfterAll
    static void stopContainers() {
        mysql.stop();
        redis.stop();
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TaskRepository taskRepository;

    @Test
    void endToEnd_TaskMovesFromPendingToTriggered() throws Exception {
        String taskId = "test-redis-123";

        // POST a task scheduled to trigger soon
        String body = """
        {
          "taskId": "%s",
          "executeAt": "%s",
          "payload": {
            "type": "email",
            "target": "hello@example.com",
            "message": "integration test"
          }
        }
        """.formatted(taskId, LocalDateTime.now().plusSeconds(5));

        mockMvc.perform(post("/tasks")
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isOk());

        // Wait up to ~10s for RedisDelayWorker to process
        Task triggered = null;
        for (int i = 0; i < 10; i++) {
            Thread.sleep(1000);
            triggered = taskRepository.findByTaskId(taskId).orElse(null);
            if (triggered != null && "triggered".equals(triggered.getStatus())) break;
        }

        assertThat(triggered).isNotNull();
        assertThat(triggered.getStatus()).isEqualTo("triggered");
    }
}
