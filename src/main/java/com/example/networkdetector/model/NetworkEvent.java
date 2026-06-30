package com.example.networkdetector.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "network_events")
public class NetworkEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String payload;
    private float classificationScore;
    private String safetyStatus; // "SAFE" or "THREAT"
    private LocalDateTime timestamp;

    public NetworkEvent() {}

    public NetworkEvent(String payload, float classificationScore, String safetyStatus, LocalDateTime timestamp) {
        this.payload = payload;
        this.classificationScore = classificationScore;
        this.safetyStatus = safetyStatus;
        this.timestamp = timestamp;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public float getClassificationScore() {
        return classificationScore;
    }

    public void setClassificationScore(float classificationScore) {
        this.classificationScore = classificationScore;
    }

    public String getSafetyStatus() {
        return safetyStatus;
    }

    public void setSafetyStatus(String safetyStatus) {
        this.safetyStatus = safetyStatus;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }
}
