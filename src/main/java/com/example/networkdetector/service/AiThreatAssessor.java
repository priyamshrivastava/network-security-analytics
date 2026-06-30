package com.example.networkdetector.service;

import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.stereotype.Service;
import java.time.Duration;

@Service
public class AiThreatAssessor {

    // Configure a lightweight local model runner (e.g., local Ollama instance on port 11434)
    private final OpenAiChatModel aiClient = OpenAiChatModel.builder()
            .baseUrl("http://localhost:11434/v1") // Points to local Ollama runner
            .apiKey("ollama") // Local execution bypasses API key constraints
            .modelName("llama3:8b") // High-speed, high-accuracy security analysis model
            .timeout(Duration.ofSeconds(10))
            .build();

    public String analyzeThreat(String attackType, String rawPayload) {
        String systemPrompt = """
            You are an elite automated Incident Response System. Analyze the following intercepted cyber attack.
            Provide a strict 3-line response containing exactly:
            1. DAMAGE TYPE: What assets, databases, or services are at risk.
            2. IMMEDIATE ACTION: What command or switch the admin must execute right now to mitigate the threat.
            3. FUTURE PREVENTION: How to patch the source code or network rules permanently to ensure this never happens again.
            Be concise, explicit, and jargon-free.
            
            INTERCEPTED ATTACK TYPE: %s
            MALICIOUS PAYLOAD: %s
            """;

        try {
            return aiClient.generate(String.format(systemPrompt, attackType, rawPayload));
        } catch (Exception e) {
            // Safe fallback response if the local AI engine is booting up or processing queues
            return "DAMAGE TYPE: Potential Data Exposure / Service Downtime.\n" +
                   "IMMEDIATE ACTION: Terminate the source network socket connection drop immediately.\n" +
                   "FUTURE PREVENTION: Implement parameterized application inputs and deploy firewall rate-limits.";
        }
    }
}
