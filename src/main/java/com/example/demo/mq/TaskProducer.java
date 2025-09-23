package com.example.demo.mq;

import com.example.demo.model.Task;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.common.message.Message;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

@Component
public class TaskProducer {
    private DefaultMQProducer producer;

    // Hardcoded values for now
    private static final String NAMESRV_ADDR = "localhost:9876";
    private static final String TOPIC_NAME = "task-schedule-topic";

    @PostConstruct
    public void start() throws Exception {
        producer = new DefaultMQProducer("task_scheduler_group");
        producer.setNamesrvAddr(NAMESRV_ADDR);
        producer.setSendMsgTimeout(10000); // 10s timeout
        producer.start();
        System.out.println("RocketMQ Producer started with topic " + TOPIC_NAME);
    }

    public void sendTask(Task task) throws Exception {
        String body = String.format(
                "{\"taskId\":\"%s\",\"type\":\"%s\",\"target\":\"%s\",\"message\":\"%s\"}",
                task.getTaskId(),
                task.getPayloadType(),
                task.getPayloadTarget(),
                task.getPayloadMessage()
        );

        // Use hardcoded topic
        Message msg = new Message(TOPIC_NAME, body.getBytes());
        SendResult result = producer.send(msg);
        System.out.println("RocketMQ send result: " + result);
    }

    @PreDestroy
    public void shutdown() {
        if (producer != null) {
            producer.shutdown();
        }
    }
}
