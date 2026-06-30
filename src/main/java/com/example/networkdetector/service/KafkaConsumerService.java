package com.example.networkdetector.service;

import com.example.networkdetector.model.NetworkEvent;
import com.example.networkdetector.repository.NetworkEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

@Service
public class KafkaConsumerService {

    private static final Logger logger = LoggerFactory.getLogger(KafkaConsumerService.class);

    private final NetworkEventRepository repository;
    private final ObjectMapper objectMapper;
    private final SseBroadcasterService broadcasterService;

    @Autowired
    public KafkaConsumerService(NetworkEventRepository repository, ObjectMapper objectMapper, SseBroadcasterService broadcasterService) {
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.broadcasterService = broadcasterService;
    }

    @KafkaListener(topics = "network-alerts", groupId = "network-detector-group")
    public void consume(String message) {
        logger.info("Consumed Kafka message from topic 'network-alerts': {}", message);
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> data = objectMapper.readValue(message, Map.class);
            
            String payload = (String) data.get("payload");
            float score = ((Double) data.get("classificationScore")).floatValue();
            String status = (String) data.get("safetyStatus");
            String timestampStr = (String) data.get("timestamp");
            LocalDateTime timestamp = LocalDateTime.parse(timestampStr);

            NetworkEvent event = new NetworkEvent(payload, score, status, timestamp);
            repository.save(event);
            logger.info("Successfully persisted network event to PostgreSQL database with ID: {}", event.getId());
            
            // Broadcast the updated count to flip the monolithic counter
            broadcasterService.broadcastDbCount(repository.count());
        } catch (Exception e) {
            logger.error("Failed to parse and persist network event alert", e);
        }
    }
}
