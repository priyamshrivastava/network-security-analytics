# Walkthrough: AI-Powered Premium Executive Network Security Dashboard

We have upgraded the real-time dashboard to a **Premium Executive Analytics Control Center**, shifting the styling to a dark sapphire/slate digital monitor, and integrating **local LLM-based Threat Assessment** using LangChain4j and Ollama.

## Architecture and Telemetry Pipelines

```mermaid
sequenceDiagram
    participant Sniffer as Hardware Netstat Sniffer
    participant Netty as Netty Server (Port 9999)
    participant Engine as Anomaly Service (Java)
    participant Ollama as Local Ollama Runner (llama3:8b)
    participant Kafka as Kafka Broker (Port 9092)
    participant Consumer as Kafka Consumer Service
    participant DB as PostgreSQL DB
    participant SSE as SSE Broadcaster (Port 8081)
    participant UI as Next.js React UI (Port 3001)

    %% 1. Ingestion Loop
    Sniffer->>Engine: Poll Delta and Evaluate
    Engine->>SSE: Broadcast Telemetry Object
    SSE->>UI: Stream Event: 'packet' (Resets stopwatch)

    %% 2. Cognitive Threat Assessor
    Note over Engine: Exploit Triggered: SELECT * or DROP TABLE
    Engine->>Ollama: Generate threat analysis payload
    Ollama-->>Engine: 3-line response (Damage, Mitigation, Patch)
    Engine->>Kafka: Publish Alert JSON with 'aiAnalysis'
    Engine->>SSE: Broadcast Threat to UI with 'aiAnalysis'
    
    %% 3. Persistence Loop
    Kafka->>Consumer: Consume Alert Payload
    Consumer->>DB: Save to network_events
    Consumer->>SSE: Broadcast Updated Count
    SSE->>UI: Stream Event: 'dbCount'
```

---

## Front-End Core Visual Components

1. **Cognitive Incident Reports (Threat Vault Cards)**:
   - Suspicious packets (DDoS attacks or Injection exploits) are isolated into a dedicated vault sidebar.
   - Cards split the AI's 3-line incident response text (`DAMAGE TYPE`, `IMMEDIATE ACTION`, `FUTURE PREVENTION`) into highly structured, color-coded rows for immediate actionability by operators.
   
2. **System Health Radar (Wavelength AreaChart)**:
   - Uses `recharts` to render a dynamic, slow-rolling AreaChart mapping traffic packet size.
   - Extracts raw byte sizes from packet payloads (e.g. `LIVE_NIC_BYTE_SIZE_1245` -> `1245`) in real-time, creating a visually jagged, highly active cyber-wave spline.

3. **Real-Time Stopwatch Timer**:
   - In the header, a millisecond counter displays the time elapsed since the last packet was received (`CONNECTED • {ms}ms ago`).
   - Every time a physical network packet is parsed, the stopwatch instantly flashes and resets back to `0ms`, visually proving the pipeline is alive and breathing.

4. **Incident Deep-Dive Modal**:
   - Clicking on any threat card overlays a frosted-glass backdrop modal presenting detailed telemetry: classification status, anomaly score, origin IP, ingestion velocity, and the cognitive incident report block.

5. **Sapphire Blue Slate Aesthetic**:
   - Designed on a deep dark obsidian canvas (`#0a0d14`).
   - Adapts dynamically to system states: green/sapphire under normal operational loads, amber warning for anomalies, and crimson red (`#ff4d4d`) for breach conditions.

---

## Verification Logs

The local LangChain4j threat assessor intercepts exploits and queries the local LLM running llama3:8b, fallback is mapped seamlessly to ensure continuous operations:
```text
2026-07-01T02:32:07.374+05:30  INFO 6548 --- [ai-network-detector] [ntLoopGroup-3-1] c.e.n.netty.TcpServerHandler             : TCP received message: SELECT * FROM users

2026-07-01T02:32:08.915+05:30  INFO 6548 --- [ai-network-detector] [ntLoopGroup-3-1] c.e.n.service.AnomalyDetectionService    : Successfully published threat record to Kafka topic 'network-alerts': {"safetyStatus":"INJECTION_ATTACK","score":85.0,"epochTimestamp":1782853328914,"classificationScore":85.0,"payload":"SELECT * FROM users","payloadPreview":"SELECT * FROM users","origin":"127.0.0.1","aiAnalysis":"DAMAGE TYPE: Potential Data Exposure / Service Downtime.\nIMMEDIATE ACTION: Terminate the source network socket connection drop immediately.\nFUTURE PREVENTION: Implement parameterized application inputs and deploy firewall rate-limits.","currentRate":1,"status":"INJECTION_ATTACK","timestamp":"2026-07-01T02:32:08.914700800"}

2026-07-01T02:32:09.095+05:30  INFO 6548 --- [ai-network-detector] [ntainer#0-0-C-1] c.e.n.service.KafkaConsumerService       : Consumed Kafka message from topic 'network-alerts': {"safetyStatus":"INJECTION_ATTACK","score":85.0,"epochTimestamp":1782853328914,"classificationScore":85.0,"payload":"SELECT * FROM users","payloadPreview":"SELECT * FROM users","origin":"127.0.0.1","aiAnalysis":"DAMAGE TYPE: Potential Data Exposure / Service Downtime.\nIMMEDIATE ACTION: Terminate the source network socket connection drop immediately.\nFUTURE PREVENTION: Implement parameterized application inputs and deploy firewall rate-limits.","currentRate":1,"status":"INJECTION_ATTACK","timestamp":"2026-07-01T02:32:08.914700800"}
```
The executive dashboard is fully online at `http://localhost:3001` with real-time AI analytics.
