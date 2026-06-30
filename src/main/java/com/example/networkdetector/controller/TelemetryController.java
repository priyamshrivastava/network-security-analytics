package com.example.networkdetector.controller;

import com.example.networkdetector.repository.NetworkEventRepository;
import com.example.networkdetector.service.SseBroadcasterService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@CrossOrigin(origins = "*") // Allow access from frontend application
public class TelemetryController {

    private final SseBroadcasterService broadcasterService;
    private final NetworkEventRepository repository;

    @Autowired
    public TelemetryController(SseBroadcasterService broadcasterService, NetworkEventRepository repository) {
        this.broadcasterService = broadcasterService;
        this.repository = repository;
    }

    @GetMapping(value = "/api/stream", produces = "text/event-stream")
    public SseEmitter streamTelemetry() {
        // Emitter with 30 minute timeout
        SseEmitter emitter = new SseEmitter(1800000L);
        broadcasterService.addEmitter(emitter);
        return emitter;
    }

    @GetMapping("/api/events/count")
    public long getEventCount() {
        return repository.count();
    }

    @GetMapping("/api/test/send")
    public String sendTestPayload(@RequestParam String payload) {
        try {
            // Spin up a quick TCP Socket client to send the packet to Netty on 9999
            try (java.net.Socket socket = new java.net.Socket("localhost", 9999);
                 java.io.InputStream in = socket.getInputStream();
                 java.io.OutputStream out = socket.getOutputStream()) {
                
                // Read/drain the server welcome message first to prevent TCP Reset (RST) on close
                byte[] temp = new byte[1024];
                int bytesRead = in.read(temp);
                
                // Write payload with newline as Netty TCP server expects delimiter
                out.write((payload + "\n").getBytes());
                out.flush();
                
                // Drain Netty's classification response before closing
                int responseBytes = in.read(temp);
                
                // Graceful TCP shutdown sequence
                socket.shutdownOutput();
                Thread.sleep(50);
            }
            return "Successfully sent payload to Netty server";
        } catch (Exception e) {
            return "Failed to deliver payload: " + e.getMessage();
        }
    }
}
