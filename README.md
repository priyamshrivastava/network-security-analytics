# 🛡️ Network Security Analytics

> AI-powered real-time network monitoring platform built with Spring Boot, React, Apache Kafka, Pcap4J, PostgreSQL, and Ollama.

<p align="center">
  <img src="https://github.com/user-attachments/assets/e2716316-ca38-4dd5-aac4-d108c06b990b" width="100%">
</p>

---

## 🚀 Overview

Network Security Analytics is a real-time cybersecurity dashboard designed to monitor live network traffic, detect suspicious activity, isolate potential attacks, and provide AI-assisted remediation recommendations.

Instead of displaying static mock data, the platform continuously processes incoming packet telemetry and visualizes network health through an interactive dashboard. Threats such as SQL Injection attempts and abnormal traffic spikes are automatically classified, logged, and presented inside an intelligent Threat Vault.

A built-in AI SecOps Copilot helps administrators understand incidents and provides practical mitigation strategies using a locally running Large Language Model.

---

# ✨ Features

- 📡 Live network packet monitoring
- ⚡ Real-time traffic visualization
- 🔥 Automatic SQL Injection detection
- 🌐 DDoS traffic anomaly detection
- 🤖 AI Security Copilot powered by Ollama
- 📊 Interactive system radar dashboard
- 📂 Threat Vault with incident history
- 🛡️ Deep traffic analysis reports
- 📈 Live anomaly scoring
- 📝 PostgreSQL audit logging
- 🔄 Apache Kafka event streaming
- 🌙 Modern cyberpunk inspired UI

---

# 🏗️ Architecture

```text
                   ┌────────────────────┐
                   │ Network Interface  │
                   │   (WiFi / LAN)     │
                   └─────────┬──────────┘
                             │
                       Pcap4J Packet Capture
                             │
                Spring Boot Threat Engine
                             │
       ┌─────────────────────┴─────────────────────┐
       │                                           │
 SQL Injection Detection                  Traffic Analysis
       │                                           │
       └──────────────┬────────────────────────────┘
                      │
               Apache Kafka Events
                      │
              Server Sent Events (SSE)
                      │
              React + TypeScript UI
                      │
       ┌──────────────┴──────────────┐
       │                             │
 Threat Vault                 AI Copilot
       │                             │
 PostgreSQL                    Ollama LLM
```

---

# ⚙️ Tech Stack

| Category | Technology |
|-----------|------------|
| Frontend | React, TypeScript, Tailwind CSS |
| Charts | Recharts |
| Backend | Spring Boot |
| Language | Java 17 |
| Packet Capture | Pcap4J |
| Streaming | Apache Kafka |
| AI | LangChain4J + Ollama |
| Database | PostgreSQL |
| Build Tool | Maven |
| Communication | Server-Sent Events (SSE) |

---

# 🖥️ Dashboard Preview

## Main Dashboard

<img src="https://github.com/user-attachments/assets/e2716316-ca38-4dd5-aac4-d108c06b990b"/>

---

## Threat Vault

<img src="https://github.com/user-attachments/assets/51a0d332-fba8-491c-8971-dcfbf56d69b1"/>

Automatically isolates detected attacks while preserving live monitoring.

---

## Deep Traffic Analysis

<img src="https://github.com/user-attachments/assets/838a2f9e-8a04-4e59-ab50-de4c04e90ec0"/>

Detailed forensic report including:

- Threat classification
- Network origin
- Packet velocity
- Damage assessment
- AI remediation recommendations

---

## Live Network Radar

<img src="https://github.com/user-attachments/assets/bd6008c7-11dc-4272-9984-25ff737aa8f2"/>

Displays:

- Current packet velocity
- Active payload size
- Anomaly index
- Network activity trend

---

# 🤖 AI Security Copilot

The integrated AI assistant can:

- Explain detected threats
- Recommend mitigation strategies
- Suggest secure coding practices
- Provide firewall recommendations
- Explain SQL Injection attacks
- Help administrators understand network events

Everything runs locally using Ollama.

---

# 🔍 Threat Detection

Current supported detections include:

## SQL Injection

Detects suspicious payloads such as

```sql
SELECT *
DROP TABLE
UNION SELECT
OR 1=1
```

The system immediately

- isolates the threat
- stores the event
- updates anomaly score
- generates AI remediation

---

## DDoS Detection

Monitors

- packets/sec
- traffic bursts
- abnormal request spikes

If traffic exceeds configured thresholds the dashboard automatically enters alert mode.

---

# 📂 Project Structure

```text
network-security-analytics
│
├── backend
├── frontend
├── dashboard
├── src
├── pom.xml
├── docker-compose.yml
├── prometheus.yml
├── model.onnx
└── README.md
```

---

# 🚀 Getting Started

## Clone

```bash
git clone https://github.com/yourusername/network-security-analytics.git
```

## Backend

```bash
cd backend

mvn clean install

mvn spring-boot:run
```

---

## Frontend

```bash
cd frontend

npm install

npm run dev
```

---

## Kafka

Start Kafka and Zookeeper.

---

## Ollama

```bash
ollama pull llama3

ollama serve
```

---

# 📊 Core Modules

- Live Packet Capture
- Threat Engine
- AI Copilot
- Traffic Simulator
- Threat Vault
- Deep Traffic Inspector
- Event Streaming
- Dashboard Analytics

---

# 🎯 Future Improvements

- IDS Signature Engine
- ML-based anomaly detection
- GeoIP attack visualization
- Multi-node monitoring
- Email & Slack alerts
- Prometheus metrics
- Grafana dashboards
- Docker deployment
- Kubernetes support

---

# 👨‍💻 Author

**Priyam Shrivastava**

Full Stack Developer • Java Backend • AI Integration • Cybersecurity Projects

If you found this project interesting, consider giving it a ⭐.
