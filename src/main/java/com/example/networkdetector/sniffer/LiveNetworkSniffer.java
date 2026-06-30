package com.example.networkdetector.sniffer;

import com.example.networkdetector.service.AnomalyDetectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;

@Component
public class LiveNetworkSniffer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(LiveNetworkSniffer.class);

    private final AnomalyDetectionService anomalyService;
    private long packetCounter = 0;
    private volatile boolean running = true;

    public boolean isRunning() {
        return running;
    }

    public void setRunning(boolean running) {
        this.running = running;
    }

    @Autowired
    public LiveNetworkSniffer(AnomalyDetectionService anomalyService) {
        this.anomalyService = anomalyService;
    }

    @Override
    public void run(String... args) throws Exception {
        // Try starting the native Pcap sniffer
        try {
            logger.info("Initializing Live Pcap4j Network Sniffer...");
            startNativeSniffer();
        } catch (Throwable t) {
            logger.warn("Npcap/WinPcap native library (wpcap.dll) is not installed on this system, or interface is unavailable: {}", t.getMessage());
            logger.info("Falling back to Windows Interface Statistics Sniffer (netstat -e loop)...");
            startFallbackSniffer();
        }
    }

    private void startNativeSniffer() throws Exception {
        // Locate the actual network interface card on the machine
        org.pcap4j.core.PcapNetworkInterface nif = org.pcap4j.core.Pcaps.findAllDevs().get(0); 
        
        // Open a live listening channel on that hardware card
        int snapshotLength = 65536; // Capture entire packets
        int readTimeout = 10;       // 10ms timeout
        org.pcap4j.core.PcapHandle handle = nif.openLive(snapshotLength, org.pcap4j.core.PcapNetworkInterface.PromiscuousMode.PROMISCUOUS, readTimeout);

        logger.info("🚀 Pcap4j Sniffer Active with UI Lag Optimization Filter. Device: {}", nif.getDescription());

        // Loop continuously to read real traffic flowing through the interface
        Thread snifferThread = new Thread(() -> {
            try {
                while (handle.isOpen()) {
                    if (!running) {
                        Thread.sleep(250);
                        continue;
                    }
                    org.pcap4j.packet.Packet packet = handle.getNextPacket();
                    if (packet != null) {
                        packetCounter++;
                        if (packetCounter % 50 == 0) {
                            int actualByteSize = packet.length();
                            String pseudoPayload = "LIVE_TRAFFIC_SIZE_" + actualByteSize;
                            anomalyService.evaluateTraffic("LOCAL_NIC", pseudoPayload);
                        }
                    }
                }
            } catch (Exception e) {
                logger.error("Sniffer error in native capture thread: {}", e.getMessage());
            }
        });
        
        snifferThread.setDaemon(true);
        snifferThread.setName("PcapLiveNetworkSniffer");
        snifferThread.start();
    }

    private void startFallbackSniffer() {
        Thread fallbackThread = new Thread(() -> {
            long lastPackets = -1;
            long lastBytes = -1;
            while (true) {
                try {
                    long[] stats = pollNetstatStatistics();
                    if (stats != null) {
                        long currentBytes = stats[0];
                        long currentPackets = stats[1];

                        if (lastPackets != -1 && lastBytes != -1) {
                            long packetsDelta = currentPackets - lastPackets;
                            long bytesDelta = currentBytes - lastBytes;

                            if (packetsDelta > 0 && running) {
                                // Calculate average bytes per packet in this window
                                long avgBytes = bytesDelta / packetsDelta;
                                
                                // Cap loop to prevent high CPU utilization
                                long countToProcess = Math.min(5000, packetsDelta);
                                for (int i = 0; i < countToProcess; i++) {
                                    packetCounter++;
                                    if (packetCounter % 50 == 0) {
                                        anomalyService.evaluateTraffic("LOCAL_NIC", "LIVE_NIC_BYTE_SIZE_" + avgBytes);
                                    }
                                }
                                
                                if (packetsDelta > 10) {
                                    logger.info("Real-time network traffic burst detected: {} packets, delta registered: {}", packetsDelta, packetsDelta / 50);
                                }
                            }
                        }

                        lastPackets = currentPackets;
                        lastBytes = currentBytes;
                    }
                    
                    // Poll every 250ms
                    Thread.sleep(250);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    logger.error("Error in netstat fallback sniffer thread: {}", e.getMessage());
                }
            }
        });
        fallbackThread.setDaemon(true);
        fallbackThread.setName("NetstatFallbackNetworkSniffer");
        fallbackThread.start();
        logger.info("🚀 Windows Statistics Sniffer Active with UI Lag Optimization Filter.");
    }

    private long[] pollNetstatStatistics() {
        try {
            Process process = Runtime.getRuntime().exec("netstat -e");
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                long bytes = 0;
                long packets = 0;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim().replaceAll("\\s+", " ");
                    if (trimmed.toLowerCase().startsWith("bytes ")) {
                        String[] parts = trimmed.split(" ");
                        if (parts.length >= 3) {
                            bytes = Long.parseLong(parts[1]) + Long.parseLong(parts[2]);
                        }
                    } else if (trimmed.toLowerCase().startsWith("unicast packets ")) {
                        String[] parts = trimmed.split(" ");
                        if (parts.length >= 4) {
                            packets = Long.parseLong(parts[2]) + Long.parseLong(parts[3]);
                        }
                    }
                }
                return new long[]{bytes, packets};
            }
        } catch (Exception e) {
            return null;
        }
    }
}
