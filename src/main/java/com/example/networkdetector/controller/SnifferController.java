package com.example.networkdetector.controller;

import com.example.networkdetector.sniffer.LiveNetworkSniffer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/sniffer")
@CrossOrigin(origins = "http://localhost:3001")
public class SnifferController {

    @Autowired
    private LiveNetworkSniffer sniffer;

    @PostMapping("/toggle")
    public Map<String, Boolean> toggleSniffer() {
        boolean newState = !sniffer.isRunning();
        sniffer.setRunning(newState);
        return Map.of("active", newState);
    }

    @GetMapping("/status")
    public Map<String, Boolean> getSnifferStatus() {
        return Map.of("active", sniffer.isRunning());
    }
}
