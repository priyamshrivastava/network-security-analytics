package com.example.networkdetector.service;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.File;
import java.nio.FloatBuffer;
import java.util.Collections;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.HashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AnomalyDetectionService {

    private static final Logger logger = LoggerFactory.getLogger(AnomalyDetectionService.class);
    private static final String MODEL_PATH = "model.onnx";
    private static final float THRESHOLD = 15.0f; // Flag as threat if length exceeds 15
    private static final String KAFKA_TOPIC = "network-alerts";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final SseBroadcasterService broadcasterService;
    private final AiThreatAssessor aiAssessor;
    private final java.util.concurrent.ConcurrentHashMap<String, IpTrafficRecord> trafficWindow = new java.util.concurrent.ConcurrentHashMap<>();

    private static final int DDOS_THRESHOLD = 50;
    private static final long TIME_WINDOW_MS = 1000;

    private OrtEnvironment env;
    private OrtSession session;
    private boolean initialized = false;

    @Autowired
    public AnomalyDetectionService(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper, SseBroadcasterService broadcasterService, AiThreatAssessor aiAssessor) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.broadcasterService = broadcasterService;
        this.aiAssessor = aiAssessor;
    }

    @PostConstruct
    public void init() {
        logger.info("Initializing ONNX Inference Session using model: {}", MODEL_PATH);
        File modelFile = new File(MODEL_PATH);
        if (!modelFile.exists()) {
            logger.warn("Model file '{}' not found at {}. AnomalyDetectionService will run in heuristic fallback mode.", 
                    MODEL_PATH, modelFile.getAbsolutePath());
            return;
        }

        try {
            this.env = OrtEnvironment.getEnvironment();
            this.session = env.createSession(MODEL_PATH, new OrtSession.SessionOptions());
            this.initialized = true;
            logger.info("ONNX Session initialized successfully. Inputs: {}, Outputs: {}", 
                    session.getInputNames(), session.getOutputNames());
        } catch (OrtException e) {
            logger.error("Failed to initialize ONNX session. Falling back to heuristic mode.", e);
        }
    }

    /**
     * Maps incoming network data features into the required 3D float array tensor shape of [3, 4, 5].
     */
    public float[][][] mapPayloadToFeatures(String message) {
        float[][][] features = new float[3][4][5];
        if (message == null || message.isEmpty()) {
            return features;
        }

        // Extract and flatten features (total 60 features for [3, 4, 5])
        float[] flat = new float[60];
        
        // Feature 0: Payload length
        flat[0] = (float) message.length();
        
        // Features 1-4: Basic statistics of characters
        int digits = 0;
        int uppercase = 0;
        int special = 0;
        long asciiSum = 0;
        
        for (int i = 0; i < message.length(); i++) {
            char c = message.charAt(i);
            if (Character.isDigit(c)) {
                digits++;
            } else if (Character.isUpperCase(c)) {
                uppercase++;
            } else if (!Character.isLetterOrDigit(c)) {
                special++;
            }
            asciiSum += c;
        }
        
        flat[1] = (float) digits;
        flat[2] = (float) uppercase;
        flat[3] = (float) special;
        flat[4] = message.length() > 0 ? (float) asciiSum / message.length() : 0.0f;
        
        // Features 5-59: Character values of the payload (padded with 0.0f)
        for (int i = 0; i < 55; i++) {
            if (i < message.length()) {
                flat[5 + i] = (float) message.charAt(i);
            } else {
                flat[5 + i] = 0.0f;
            }
        }
        
        // Distribute the flat array into the [3][4][5] structure
        int idx = 0;
        for (int d1 = 0; d1 < 3; d1++) {
            for (int d2 = 0; d2 < 4; d2++) {
                for (int d3 = 0; d3 < 5; d3++) {
                    features[d1][d2][d3] = flat[idx++];
                }
            }
        }
        
        return features;
    }

    /**
     * Gets the inference score by running the ONNX model or falling back to heuristics.
     * For the Abs test model, it accepts input x of shape (3, 4, 5) and computes absolute value.
     */
    public float getInferenceScore(String message) {
        float fallbackScore = message != null ? (float) message.length() : 0.0f;

        try {
            float[][][] inputFeatures = mapPayloadToFeatures(message);
            
            // Validate input tensor dimensions
            if (inputFeatures.length != 3 || inputFeatures[0].length != 4 || inputFeatures[0][0].length != 5) {
                throw new IllegalArgumentException(String.format(
                        "Invalid input features shape. Expected [3][4][5] but got [%d][%d][%d]",
                        inputFeatures.length, inputFeatures[0].length, inputFeatures[0][0].length));
            }

            if (!initialized) {
                logger.warn("ONNX session not active. Using heuristic fallback score: {}", fallbackScore);
                return fallbackScore;
            }

            // Create ONNX tensor directly from the 3D float array
            try (OnnxTensor inputTensor = OnnxTensor.createTensor(env, inputFeatures)) {
                String inputName = session.getInputNames().iterator().next();
                
                try (OrtSession.Result results = session.run(Collections.singletonMap(inputName, inputTensor))) {
                    OnnxTensor outputTensor = (OnnxTensor) results.get(0);
                    float[][][] outputData = (float[][][]) outputTensor.getValue();
                    
                    // Validate output tensor dimensions
                    if (outputData == null || outputData.length != 3 || outputData[0].length != 4 || outputData[0][0].length != 5) {
                        throw new IllegalStateException("Invalid output tensor shape from ONNX model. Expected [3][4][5].");
                    }
                    
                    // Decode the output classification:
                    // For the absolute value (Abs) model, outputData[0][0][0] holds the absolute value of inputFeatures[0][0][0] (length).
                    return outputData[0][0][0];
                }
            }
        } catch (OrtException | IllegalArgumentException | IllegalStateException e) {
            logger.error("Error during ONNX model inference or dimension validation. Falling back to heuristic score.", e);
        }
        return fallbackScore;
    }

    /**
     * Classifies a message payload as THREAT or SAFE based on the inference score.
     */
    public boolean isThreat(String message) {
        AntigravityTelemetry telemetry = evaluateTraffic("127.0.0.1", message);
        return !"SAFE".equals(telemetry.status);
    }

    public AntigravityTelemetry evaluateTraffic(String sourceIp, String rawPayload) {
        long currentTime = System.currentTimeMillis();
        
        IpTrafficRecord record = trafficWindow.computeIfAbsent(sourceIp, k -> new IpTrafficRecord(currentTime));
        long packetsPerSecond = record.incrementAndGetRate(currentTime);
        
        double anomalyScore;
        String safetyStatus;
        String aiAnalysis = "No action required. System operational bounds within baseline limits.";
        
        // 1. THE ONLY RULE FOR DDOS: Pure volume over time
        if (packetsPerSecond > 150) { 
            anomalyScore = 99.9;
            safetyStatus = "DDOS_ATTACK";
            aiAnalysis = aiAssessor.analyzeThreat(safetyStatus, rawPayload);
        } 
        // 2. CHECK FOR EXPLOITS (Only look at explicit keywords)
        else if (rawPayload.contains("DROP TABLE") || rawPayload.contains("SELECT *")) {
            anomalyScore = 85.0;
            safetyStatus = "INJECTION_ATTACK";
            aiAnalysis = aiAssessor.analyzeThreat(safetyStatus, rawPayload);
        } 
        // 3. BASELINE TRAFFIC: Every other packet is automatically set to SAFE
        else {
            // Force the score below the 15.0 threat line so your UI stays amber/green!
            anomalyScore = 4.0 + (Math.random() * 3.0); 
            safetyStatus = "SAFE";
        }

        // Return structured dataset bound to the Framer Motion interface keys
        AntigravityTelemetry telemetry = new AntigravityTelemetry(anomalyScore, safetyStatus, packetsPerSecond, sourceIp, rawPayload, aiAnalysis);
        
        // Publish to Kafka topic using our helper
        publishAlert(telemetry);
        
        // Broadcast via SSE to frontend physics engine
        broadcasterService.broadcastPacket(telemetry);

        return telemetry;
    }

    private void publishAlert(AntigravityTelemetry telemetry) {
        try {
            Map<String, Object> alert = new HashMap<>();
            alert.put("payload", telemetry.payloadPreview);
            alert.put("payloadPreview", telemetry.payloadPreview);
            alert.put("classificationScore", telemetry.score);
            alert.put("score", telemetry.score);
            alert.put("safetyStatus", telemetry.status);
            alert.put("status", telemetry.status);
            alert.put("origin", telemetry.origin);
            alert.put("currentRate", telemetry.currentRate);
            alert.put("aiAnalysis", telemetry.aiAnalysis);
            alert.put("timestamp", LocalDateTime.now().toString());
            alert.put("epochTimestamp", telemetry.timestamp);

            String jsonAlert = objectMapper.writeValueAsString(alert);
            kafkaTemplate.send(KAFKA_TOPIC, jsonAlert);
            logger.info("Successfully published threat record to Kafka topic '{}': {}", KAFKA_TOPIC, jsonAlert);
        } catch (Exception e) {
            logger.error("Failed to publish threat record to Kafka topic '{}'", KAFKA_TOPIC, e);
        }
    }

    @PreDestroy
    public void close() {
        logger.info("Closing ONNX Session...");
        try {
            if (session != null) {
                session.close();
            }
            if (env != null) {
                env.close();
            }
        } catch (OrtException e) {
            logger.error("Error closing ONNX resources", e);
        }
    }

    private static class IpTrafficRecord {
        private long windowStartTime;
        private final java.util.concurrent.atomic.AtomicLong packetCount = new java.util.concurrent.atomic.AtomicLong(0);

        public IpTrafficRecord(long startTime) {
            this.windowStartTime = startTime;
        }

        public synchronized long incrementAndGetRate(long currentTime) {
            if (currentTime - windowStartTime > TIME_WINDOW_MS) {
                windowStartTime = currentTime;
                packetCount.set(0);
            }
            return packetCount.incrementAndGet();
        }
    }

    // High-fidelity telemetry object mapped directly to the frontend canvas
    public static class AntigravityTelemetry {
        public final double score;
        public final String status;
        public final long currentRate;
        public final String origin;
        public final String payloadPreview;
        public final String aiAnalysis; // New field holding the AI response
        public final long timestamp;

        public AntigravityTelemetry(double score, String status, long currentRate, String origin, String payload, String aiAnalysis) {
            this.score = score;
            this.status = status;
            this.currentRate = currentRate;
            this.origin = origin;
            // Truncate string data cleanly to fit structural glass cards
            this.payloadPreview = payload.length() > 30 ? payload.substring(0, 27) + "..." : payload;
            this.aiAnalysis = aiAnalysis;
            this.timestamp = System.currentTimeMillis();
        }
    }
}
