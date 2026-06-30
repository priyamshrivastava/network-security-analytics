package com.example.networkdetector.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.example.networkdetector.repository.NetworkEventRepository;

import jakarta.annotation.PostConstruct;
import javax.management.NotificationEmitter;
import javax.management.NotificationListener;
import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
@EnableScheduling
public class SseBroadcasterService {

    private static final Logger logger = LoggerFactory.getLogger(SseBroadcasterService.class);
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final NetworkEventRepository repository;
    private final MemoryMXBean memoryMXBean = ManagementFactory.getMemoryMXBean();

    @Autowired
    public SseBroadcasterService(NetworkEventRepository repository) {
        this.repository = repository;
    }

    @PostConstruct
    public void init() {
        logger.info("Initializing SSE Broadcaster and JMX GC Notification Listener...");
        registerGcListener();
    }

    public void addEmitter(SseEmitter emitter) {
        this.emitters.add(emitter);
        emitter.onCompletion(() -> this.emitters.remove(emitter));
        emitter.onTimeout(() -> this.emitters.remove(emitter));
        emitter.onError((e) -> this.emitters.remove(emitter));

        // Immediately send current total audited count to synchronize the counter
        try {
            long totalCount = repository.count();
            Map<String, Object> initData = new HashMap<>();
            initData.put("type", "INIT");
            initData.put("totalCount", totalCount);
            emitter.send(SseEmitter.event().name("init").data(initData));
        } catch (IOException e) {
            logger.error("Failed to send initial SSE sync to client", e);
            emitter.completeWithError(e);
        }
    }

    public void broadcastPacket(String payload, double score, String status) {
        Map<String, Object> data = new HashMap<>();
        data.put("payload", payload);
        data.put("score", score);
        data.put("status", status);
        data.put("timestamp", java.time.LocalDateTime.now().toString());

        sendEvent("packet", data);
    }

    public void broadcastPacket(com.example.networkdetector.service.AnomalyDetectionService.AntigravityTelemetry telemetry) {
        Map<String, Object> data = new HashMap<>();
        data.put("payload", telemetry.payloadPreview);
        data.put("score", telemetry.score);
        data.put("status", telemetry.status);
        data.put("origin", telemetry.origin);
        data.put("currentRate", telemetry.currentRate);
        data.put("aiAnalysis", telemetry.aiAnalysis);
        data.put("timestamp", java.time.LocalDateTime.now().toString());

        sendEvent("packet", data);
    }

    public void broadcastDbCount(long count) {
        Map<String, Object> data = new HashMap<>();
        data.put("totalCount", count);
        sendEvent("dbCount", data);
    }

    private void sendEvent(String name, Object data) {
        List<SseEmitter> deadEmitters = new CopyOnWriteArrayList<>();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name(name).data(data));
            } catch (Exception e) {
                deadEmitters.add(emitter);
            }
        }
        emitters.removeAll(deadEmitters);
    }

    @Scheduled(fixedRate = 1000)
    public void broadcastMemoryTelemetry() {
        if (emitters.isEmpty()) {
            return;
        }
        try {
            MemoryUsage heap = memoryMXBean.getHeapMemoryUsage();
            MemoryUsage nonHeap = memoryMXBean.getNonHeapMemoryUsage();

            Map<String, Object> telemetry = new HashMap<>();
            telemetry.put("heapUsedMb", (double) heap.getUsed() / (1024 * 1024));
            telemetry.put("heapMaxMb", (double) heap.getMax() / (1024 * 1024));
            telemetry.put("nonHeapUsedMb", (double) nonHeap.getUsed() / (1024 * 1024));
            telemetry.put("gcEvent", false);
            telemetry.put("timestamp", java.time.LocalDateTime.now().toString());

            sendEvent("telemetry", telemetry);
        } catch (Exception e) {
            logger.error("Error broadcasting memory telemetry", e);
        }
    }

    private void registerGcListener() {
        try {
            List<GarbageCollectorMXBean> gcBeans = ManagementFactory.getGarbageCollectorMXBeans();
            for (GarbageCollectorMXBean gcBean : gcBeans) {
                if (gcBean instanceof NotificationEmitter) {
                    NotificationEmitter emitter = (NotificationEmitter) gcBean;
                    NotificationListener listener = (notification, handback) -> {
                        if (notification.getType().equals("com.sun.management.gc.notification")) {
                            logger.info("JVM GC Sweep detected: {}", notification.getMessage());
                            
                            // Send custom telemetry event flagging gcEvent = true
                            MemoryUsage heap = memoryMXBean.getHeapMemoryUsage();
                            Map<String, Object> gcTelemetry = new HashMap<>();
                            gcTelemetry.put("heapUsedMb", (double) heap.getUsed() / (1024 * 1024));
                            gcTelemetry.put("heapMaxMb", (double) heap.getMax() / (1024 * 1024));
                            gcTelemetry.put("gcEvent", true);
                            gcTelemetry.put("gcMessage", notification.getMessage());
                            gcTelemetry.put("timestamp", java.time.LocalDateTime.now().toString());

                            sendEvent("telemetry", gcTelemetry);
                        }
                    };
                    emitter.addNotificationListener(listener, null, null);
                }
            }
        } catch (Exception e) {
            logger.warn("Failed to register JMX GC Listener. GC notifications will not be sent.", e);
        }
    }
}
