'use client';

import React, { useEffect, useState, useRef } from 'react';
import { ResponsiveContainer, AreaChart, Area, YAxis } from 'recharts';
import { motion, AnimatePresence } from 'framer-motion';
import { 
  Activity, Database, Cpu, Zap, ShieldAlert, ShieldCheck, 
  Server, Wifi, WifiOff, Send, Terminal, MessageSquare, Bot,
  Power, PowerOff
} from 'lucide-react';

interface TelemetryData {
  score: number;
  status: string;
  currentRate: number;
  origin: string;
  payloadPreview: string;
  aiAnalysis: string;
  timestamp: number;
}

interface ChartNode {
  time: string;
  rate: number;
}

interface ChatMessage {
  sender: 'user' | 'ai';
  text: string;
}

export default function LuxuryExecutiveDashboard() {
  const [connected, setConnected] = useState(false);
  const [totalCount, setTotalCount] = useState<number>(0);
  const [metrics, setMetrics] = useState<TelemetryData>({
    score: 0.0,
    status: "SAFE",
    currentRate: 0,
    origin: "LOCAL_NIC",
    payloadPreview: "Establishing network bridge...",
    aiAnalysis: "No action required. System operational bounds within baseline limits.",
    timestamp: Date.now()
  });

  const [threatVault, setThreatVault] = useState<TelemetryData[]>([]);
  const [selectedIncident, setSelectedIncident] = useState<TelemetryData | null>(null);
  const [waveData, setWaveData] = useState<ChartNode[]>([]);
  const [msSinceLastPacket, setMsSinceLastPacket] = useState(0);

  // Simulation states
  const [customPayload, setCustomPayload] = useState('');
  const [isSending, setIsSending] = useState(false);
  const [stimulationResult, setStimulationResult] = useState<string | null>(null);

  // Sniffer toggle state
  const [snifferActive, setSnifferActive] = useState(true);

  // AI Copilot Chat states
  const [chatInput, setChatInput] = useState('');
  const [chatMessages, setChatMessages] = useState<ChatMessage[]>([
    { sender: 'ai', text: 'SecOps Copilot online. Drop a threat from the vault or ask me anything about live network traffic.' }
  ]);
  const [isTyping, setIsTyping] = useState(false);
  const chatEndRef = useRef<HTMLDivElement>(null);

  // Auto-scroll chat to bottom on new messages
  useEffect(() => {
    chatEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [chatMessages, isTyping]);

  useEffect(() => {
    // 1. Initialize an empty smooth baseline wave chart
    const initialWave = Array.from({ length: 30 }, (_, i) => ({
      time: i.toString(),
      rate: 0
    }));
    setWaveData(initialWave);

    // 2. Start the live stopwatch timer to show constant movement
    const timer = setInterval(() => {
      setMsSinceLastPacket((prev) => prev + 50);
    }, 50);

    // 3. Open the live data stream connection
    const eventSource = new EventSource('http://localhost:8081/api/stream');

    eventSource.onopen = () => {
      setConnected(true);
    };

    eventSource.onerror = () => {
      setConnected(false);
    };

    // Initial Sync
    eventSource.addEventListener('init', (e: any) => {
      try {
        const data = JSON.parse(e.data);
        setTotalCount(data.totalCount || 0);
      } catch (err) {
        console.error('Failed to parse init event:', err);
      }
    });

    // Network packet intake
    eventSource.addEventListener('packet', (e: any) => {
      try {
        const data = JSON.parse(e.data);
        const liveData: TelemetryData = {
          score: data.score || data.classificationScore || 0,
          status: data.status || data.safetyStatus || "SAFE",
          currentRate: data.currentRate || 1,
          origin: data.origin || "LOCAL_NIC",
          payloadPreview: data.payload || data.payloadPreview || "",
          aiAnalysis: data.aiAnalysis || "No action required. System operational bounds within baseline limits.",
          timestamp: data.epochTimestamp || Date.now()
        };

        setMetrics(liveData);
        setMsSinceLastPacket(0); // Reset timer instantly on packet arrival
        
        // EXTRACT THE REAL HARDWARE BYTE SIZE FROM THE PAYLOAD STRING
        // Example: "LIVE_NIC_BYTE_SIZE_1067" -> extracts 1067
        const matches = liveData.payloadPreview.match(/\d+$/);
        const currentByteSize = matches ? parseInt(matches[0], 10) : 0;

        // Push new speed metric to the rolling wavelength chart
        setWaveData((prev) => {
          const nextWave = [...prev.slice(1), { 
            time: new Date(liveData.timestamp).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' }), 
            // Track byte size instead of packet rate to generate immediate visual waves!
            rate: currentByteSize 
          }];
          return nextWave;
        });

        if (liveData.status !== "SAFE") {
          setThreatVault((prev) => [liveData, ...prev.slice(0, 19)]);
        }
      } catch (err) {
        console.error('Failed to parse packet event:', err);
      }
    });

    // Database counter updates
    eventSource.addEventListener('dbCount', (e: any) => {
      try {
        const data = JSON.parse(e.data);
        setTotalCount(data.totalCount);
      } catch (err) {
        console.error('Failed to parse dbCount event:', err);
      }
    });

    // Fetch initial count in case SSE takes time
    fetch('http://localhost:8081/api/events/count')
      .then(res => res.json())
      .then(data => setTotalCount(data))
      .catch(err => console.error('Failed to fetch initial count:', err));

    // Fetch initial sniffer status
    fetch('http://localhost:8081/api/sniffer/status')
      .then(res => res.json())
      .then(data => setSnifferActive(data.active))
      .catch(err => console.error('Failed to fetch sniffer status:', err));

    return () => {
      eventSource.close();
      clearInterval(timer);
    };
  }, []);

  // Traffic stimulator client triggers
  const triggerTraffic = async (payloadText: string) => {
    setIsSending(true);
    setStimulationResult(null);
    try {
      const response = await fetch(`http://localhost:8081/api/test/send?payload=${encodeURIComponent(payloadText)}`);
      const resText = await response.text();
      setStimulationResult(resText);
      if (payloadText === customPayload) {
        setCustomPayload('');
      }
    } catch (err: any) {
      setStimulationResult(`Delivery failed: ${err.message}`);
    } finally {
      setIsSending(false);
    }
  };

  // AI Copilot Chat handler — sends user message + live context to Java backend
  const handleSendMessage = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!chatInput.trim()) return;

    const userMsg = chatInput;
    setChatMessages((prev) => [...prev, { sender: 'user', text: userMsg }]);
    setChatInput('');
    setIsTyping(true);

    try {
      const response = await fetch('http://localhost:8081/api/ai/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ message: userMsg, context: metrics.payloadPreview })
      });
      const data = await response.json();
      setChatMessages((prev) => [...prev, { sender: 'ai', text: data.reply }]);
    } catch (err) {
      setChatMessages((prev) => [...prev, { sender: 'ai', text: 'Error communicating with local AI engine. Ensure Ollama is running on port 11434.' }]);
    } finally {
      setIsTyping(false);
    }
  };

  // Sniffer toggle handler
  const toggleSniffer = async () => {
    try {
      const res = await fetch('http://localhost:8081/api/sniffer/toggle', { method: 'POST' });
      const data = await res.json();
      setSnifferActive(data.active);
    } catch (err) {
      console.error('Failed to toggle sniffer:', err);
    }
  };

  const isBreached = metrics.status === "DDOS_ATTACK";
  const isWarning = metrics.status === "INJECTION_ATTACK";
  const systemStatus = isBreached ? "BREACH" : isWarning ? "WARNING" : "OPERATIONAL";

  const themeColor = isBreached ? "#ff4d4d" : isWarning ? "#ffcc00" : "#00d2ff";
  const bgGlow = isBreached ? "rgba(255, 77, 77, 0.04)" : isWarning ? "rgba(255, 204, 0, 0.02)" : "rgba(0, 210, 255, 0.01)";

  return (
    <div style={{ backgroundColor: '#0a0d14', color: '#eaedf5', minHeight: '100vh' }} className="flex-1 flex flex-col p-6 md:p-10 max-w-[1600px] mx-auto w-full space-y-8 font-sans">
      
      {/* 👑 PREMIUM EXECUTIVE HEADER WITH ONLINE TIMING STATUS */}
      <header className="flex flex-col md:flex-row md:items-center justify-between border-b border-neutral-800/60 pb-6">
        <div>
          <div className="flex items-center space-x-2">
            <span className="text-[#00d2ff] tracking-wider text-xs font-semibold uppercase font-mono">Bio-Digital Security</span>
            <span className="px-1.5 py-0.5 rounded text-[9px] bg-neutral-900 text-neutral-500 border border-neutral-800 font-mono">v3.0 Copilot</span>
          </div>
          <h1 className="text-3xl font-semibold tracking-tight text-white mt-1">
            Network Intelligence Hub
          </h1>
          <p className="text-neutral-500 text-sm mt-1">Live hardware auditing with local AI Copilot.</p>
        </div>

        <div className="flex flex-wrap items-center gap-6 mt-4 md:mt-0 font-mono text-xs">
          {/* REAL-TIME LIVE MILLISECOND TIMER */}
          <div className="text-right">
            <div className="text-neutral-500 text-[10px] uppercase tracking-wider">STREAM TIMING</div>
            <div className="text-xs font-semibold text-[#a3e635] mt-1 flex items-center justify-end space-x-1.5">
              <span className="w-2 h-2 rounded-full bg-[#a3e635] animate-ping inline-block" />
              <span>CONNECTED • {msSinceLastPacket}ms ago</span>
            </div>
          </div>

          <div>
            <div className="text-neutral-500 text-[10px] text-right uppercase">DATABASE AUDIT REGISTRY</div>
            <div className="text-xl font-bold text-white text-right">{totalCount}</div>
          </div>
          
          <div className={`flex items-center space-x-2 px-4 py-2.5 rounded-lg border font-semibold ${
            isBreached ? 'bg-red-950/20 border-red-500/30 text-red-400' : isWarning ? 'bg-amber-950/20 border-amber-500/30 text-amber-400' : 'bg-emerald-950/20 border-emerald-500/30 text-emerald-400'
          }`}>
            <span className="w-2 h-2 rounded-full bg-current animate-pulse" />
            <span>● STATE: {metrics.status}</span>
          </div>

          <div className={`flex items-center space-x-2 px-3 py-2 rounded-lg border ${
            connected ? 'bg-emerald-950/10 border-emerald-500/20 text-emerald-400' : 'bg-rose-950/10 border-rose-500/20 text-rose-400'
          }`}>
            {connected ? <Wifi size={14} className="animate-pulse" /> : <WifiOff size={14} />}
            <span>{connected ? 'ONLINE' : 'OFFLINE'}</span>
          </div>

          {/* SNIFFER TOGGLE BUTTON */}
          <button
            onClick={toggleSniffer}
            className={`flex items-center space-x-2 px-4 py-2.5 rounded-lg border font-semibold transition-all cursor-pointer active:scale-95 ${
              snifferActive
                ? 'bg-emerald-950/20 border-emerald-500/30 text-emerald-400 hover:bg-emerald-950/30'
                : 'bg-rose-950/20 border-rose-500/30 text-rose-400 hover:bg-rose-950/30'
            }`}
          >
            {snifferActive ? <Power size={14} /> : <PowerOff size={14} />}
            <span>{snifferActive ? 'CAPTURING' : 'PAUSED'}</span>
          </button>
        </div>
      </header>

      {/* 📊 THE CORE THREE-COLUMN ANALYTICS GRID */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        
        {/* COLUMN 1: SYSTEM HEALTH RADAR CHART */}
        <div style={{ backgroundColor: '#111521', borderColor: '#1c2336' }} className="border rounded-2xl p-6 flex flex-col justify-between space-y-5">
          <div className="flex justify-between items-center border-b border-neutral-800/40 pb-4">
            <h3 className="text-sm font-semibold uppercase tracking-wider text-neutral-400 font-mono">System Radar</h3>
            <span className="text-[11px] text-neutral-500 font-mono font-bold" style={{ color: themeColor }}>PORT: 9999</span>
          </div>

          {/* DYNAMIC WAVELENGTH GRAPH CARD */}
          <div className="h-44 w-full bg-[#0c0f1a] border border-[#161c2e] rounded-xl p-3 pt-5 overflow-hidden relative">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={waveData}>
                <YAxis hide domain={[0, 'auto']} />
                <defs>
                  <linearGradient id="waveGlow" x1="0" y1="0" x2="0" y2="1">
                    <stop offset="5%" stopColor={themeColor} stopOpacity={0.2} />
                    <stop offset="95%" stopColor={themeColor} stopOpacity={0.0} />
                  </linearGradient>
                </defs>
                <Area type="monotone" dataKey="rate" stroke={themeColor} strokeWidth={2.5} fillOpacity={1} fill="url(#waveGlow)" />
              </AreaChart>
            </ResponsiveContainer>
          </div>

          <div className="grid grid-cols-2 gap-4 pt-3 border-t border-neutral-800/40">
            <div>
              <span className="text-xs text-neutral-500 font-mono block">Velocity</span>
              <h2 className="text-3xl font-semibold mt-1 font-mono" style={{ color: themeColor }}>
                {metrics.currentRate} <span className="text-sm font-normal text-neutral-500">p/s</span>
              </h2>
            </div>
            <div>
              <span className="text-xs text-neutral-500 font-mono block">Anomaly Index</span>
              <h2 className="text-3xl font-semibold mt-1 font-mono" style={{ color: themeColor }}>
                {metrics.score.toFixed(1)} <span className="text-sm font-normal text-neutral-500">/ 100</span>
              </h2>
            </div>
          </div>

          <div className="p-3 bg-[#161b2b] rounded-xl border border-[#22293f]/80 font-mono text-xs">
            <span className="text-neutral-500 block mb-1">ACTIVE PAYLOAD</span>
            <code className="text-white break-all text-[11px]">{metrics.payloadPreview}</code>
          </div>
        </div>

        {/* COLUMN 2: ISOLATED SECURITY THREAT VAULT */}
        <div className="border border-neutral-800/60 bg-[#111521] rounded-2xl p-6 flex flex-col h-[520px]">
          <div className="flex justify-between items-center border-b border-neutral-800/40 pb-3 mb-3">
            <h3 className="text-sm font-semibold uppercase tracking-wider text-neutral-400 font-mono flex items-center gap-1.5">
              <ShieldAlert size={15} className="text-red-400 animate-pulse" />
              Threat Vault
            </h3>
            <span className="text-[10px] bg-red-950/30 border border-red-500/20 text-red-400 px-2 py-0.5 rounded font-mono font-bold">
              Isolated: {threatVault.length}
            </span>
          </div>
          
          <div className="flex-1 overflow-y-auto space-y-3 pr-1">
            {threatVault.length === 0 ? (
              <div className="h-full flex flex-col items-center justify-center text-center text-neutral-500 text-xs border border-dashed border-[#22293f] rounded-xl p-4 font-mono">
                <ShieldCheck size={28} className="text-neutral-600 mb-2" />
                No anomalies detected on local network interfaces.
              </div>
            ) : (
              <AnimatePresence>
                {threatVault.map((incident, idx) => {
                  const lines = (incident.aiAnalysis || '').split('\n');
                  return (
                    <motion.div 
                      initial={{ x: 20, opacity: 0 }}
                      animate={{ x: 0, opacity: 1 }}
                      key={incident.timestamp + '_' + idx}
                      onClick={() => setSelectedIncident(incident)}
                      className="p-3 bg-red-950/15 border border-red-500/20 hover:border-red-500/40 hover:bg-red-950/25 rounded-xl cursor-pointer transition-all font-mono text-xs flex flex-col space-y-2"
                      whileHover={{ scale: 1.02 }}
                    >
                      <div className="flex justify-between items-center border-b border-red-500/20 pb-1.5">
                        <span className="text-red-400 font-bold text-[11px]">🚨 {incident.status}</span>
                        <span className="text-[9px] text-neutral-500">{new Date(incident.timestamp).toLocaleTimeString()}</span>
                      </div>
                      
                      <div className="bg-[#0f0a0b] p-2 rounded-lg border-l-4 border-red-500 text-[10px] space-y-0.5">
                        {lines.map((line, i) => (
                          <p key={i} className={i === 1 ? 'text-amber-400 font-semibold' : 'text-neutral-300'}>
                            {line}
                          </p>
                        ))}
                      </div>

                      <div className="flex justify-between items-center text-[9px]">
                        <span className="text-neutral-500 truncate max-w-[120px]">Payload: {incident.payloadPreview}</span>
                        <span className="text-[#00d2ff] hover:underline font-bold">Inspect</span>
                      </div>
                    </motion.div>
                  );
                })}
              </AnimatePresence>
            )}
          </div>
        </div>

        {/* COLUMN 3: AI INTERACTIVE COPILOT CHAT BOX */}
        <div className="border border-neutral-800/60 bg-[#111521] rounded-2xl p-6 flex flex-col h-[520px]">
          <div className="flex justify-between items-center border-b border-neutral-800/40 pb-3 mb-3">
            <h3 className="text-sm font-semibold uppercase tracking-wider text-neutral-400 font-mono flex items-center gap-1.5">
              <Bot size={15} className="text-[#00d2ff] animate-pulse" />
              AI Copilot Expert
            </h3>
            <span className="text-[10px] bg-cyan-950/30 border border-cyan-500/20 text-cyan-400 px-2 py-0.5 rounded font-mono font-bold">
              llama3:8b
            </span>
          </div>
          
          {/* Chat Messages Scroll Area */}
          <div className="flex-1 overflow-y-auto space-y-2.5 pr-1 mb-3 flex flex-col">
            {chatMessages.map((msg, i) => (
              <motion.div 
                key={i}
                initial={{ opacity: 0, y: 8 }}
                animate={{ opacity: 1, y: 0 }}
                transition={{ duration: 0.2 }}
                className={`max-w-[88%] px-3.5 py-2.5 rounded-xl font-mono text-[12px] leading-relaxed ${
                  msg.sender === 'user'
                    ? 'self-end bg-[#1c2336] text-[#00d2ff] border border-[#2b354f]'
                    : 'self-start bg-[#161b2b] text-[#eaedf5] border border-[#22293f]'
                }`}
                style={{ whiteSpace: 'pre-wrap', wordBreak: 'break-word' }}
              >
                {msg.sender === 'ai' && (
                  <span className="text-[9px] text-neutral-500 block mb-1 uppercase tracking-wider font-bold">🤖 Copilot</span>
                )}
                {msg.text}
              </motion.div>
            ))}
            {isTyping && (
              <div className="self-start text-[11px] text-neutral-500 font-mono italic flex items-center gap-2 px-3 py-2">
                <span className="w-1.5 h-1.5 rounded-full bg-cyan-400 animate-ping" />
                AI is analyzing network context...
              </div>
            )}
            <div ref={chatEndRef} />
          </div>

          {/* Chat Input Form */}
          <form onSubmit={handleSendMessage} className="flex gap-2">
            <input 
              type="text" 
              value={chatInput} 
              onChange={(e) => setChatInput(e.target.value)}
              placeholder="Ask about fixing this threat..." 
              className="flex-1 bg-[#0c0f1a] border border-[#22293f] rounded-lg text-[#eaedf5] px-3 py-2.5 text-xs font-mono placeholder-neutral-600 focus:outline-none focus:border-[#00d2ff] transition-colors"
            />
            <button 
              type="submit" 
              disabled={isTyping || !chatInput.trim()}
              className="bg-[#00d2ff] hover:bg-[#00b0d6] active:scale-95 text-[#0a0d14] border-none rounded-lg px-3.5 py-2.5 font-bold text-xs font-mono cursor-pointer transition-all disabled:opacity-40 disabled:cursor-not-allowed flex items-center gap-1.5"
            >
              <Send size={12} />
              Send
            </button>
          </form>
        </div>

      </div>

      {/* TRAFFIC STIMULATOR CONTROLS */}
      <section className="border border-neutral-800/60 bg-[#111521] rounded-2xl p-6 shadow-xl">
        <div className="flex items-center space-x-2 mb-4 border-b border-neutral-800/40 pb-3 font-mono">
          <Terminal size={15} className="text-[#00d2ff]" />
          <h2 className="text-xs uppercase tracking-widest text-neutral-400 font-bold">
            Traffic Stimulator (Network Injector Hub)
          </h2>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          <div className="flex flex-col justify-between">
            <p className="text-xs text-neutral-400 font-mono leading-relaxed">
              Inject mock packets directly into the Netty socket pool on port <span className="text-white font-bold">9999</span> to validate rate limits, DDoS attack thresholds, and SQL Injection alarms.
            </p>
            {stimulationResult && (
              <div className="mt-4 p-2 bg-black/40 border border-neutral-800 rounded-lg text-[10px] font-mono text-purple-400 truncate">
                Status: {stimulationResult}
              </div>
            )}
          </div>

          {/* Quick Buttons */}
          <div className="flex flex-col space-y-2 justify-center font-mono">
            <button
              onClick={() => triggerTraffic('safe_traffic_packet')}
              disabled={isSending}
              className="flex items-center justify-center space-x-2 bg-emerald-500/10 hover:bg-emerald-500/20 active:bg-emerald-500/30 border border-emerald-500/20 text-emerald-400 rounded-xl py-3 px-4 transition-all text-xs font-semibold cursor-pointer disabled:opacity-50"
            >
              <Send size={13} />
              <span>STIMULATE SAFE PACKET</span>
            </button>

            <button
              onClick={() => triggerTraffic('SELECT * FROM accounts; DROP TABLE users;')}
              disabled={isSending}
              className="flex items-center justify-center space-x-2 bg-rose-500/10 hover:bg-rose-500/20 active:bg-rose-500/30 border border-rose-500/20 text-rose-400 rounded-xl py-3 px-4 transition-all text-xs font-semibold cursor-pointer disabled:opacity-50"
            >
              <ShieldAlert size={13} className="text-red-400" />
              <span>STIMULATE SQL INJECTION</span>
            </button>
          </div>

          {/* Custom Send Input */}
          <div className="flex flex-col justify-center space-y-2 font-mono">
            <div className="text-[10px] uppercase text-neutral-500 tracking-wider">Custom Message</div>
            <div className="flex space-x-2">
              <input
                type="text"
                placeholder="Enter custom packet payload..."
                value={customPayload}
                onChange={(e) => setCustomPayload(e.target.value)}
                disabled={isSending}
                className="flex-1 bg-black/40 border border-neutral-800 rounded-xl px-4 py-2.5 text-xs text-white placeholder-neutral-600 focus:outline-none focus:border-[#00d2ff]"
              />
              <button
                onClick={() => triggerTraffic(customPayload)}
                disabled={isSending || !customPayload.trim()}
                className="bg-[#00d2ff] hover:bg-[#00b0d6] active:scale-95 text-black font-semibold text-xs px-4 py-2.5 rounded-xl transition-all cursor-pointer disabled:opacity-50"
              >
                Send
              </button>
            </div>
          </div>
        </div>
      </section>

      {/* --- INCIDENT DRILL-DOWN INSPECTION MODAL --- */}
      <AnimatePresence>
        {selectedIncident && (
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            className="fixed inset-0 bg-black/85 backdrop-blur-sm flex items-center justify-center z-50 p-4"
          >
            <motion.div
              initial={{ scale: 0.9, y: 20 }}
              animate={{ scale: 1, y: 0 }}
              exit={{ scale: 0.9, y: 20 }}
              className="bg-[#12131a] border-2 border-red-500/50 rounded-2xl p-6 md:p-8 max-w-lg w-full shadow-2xl font-mono text-xs"
            >
              <div className="flex items-center space-x-2 text-red-500 mb-4 pb-2 border-b border-red-500/20">
                <ShieldAlert size={18} className="animate-bounce" />
                <h3 className="text-sm font-bold uppercase tracking-wider text-red-500">Deep Traffic Analysis</h3>
              </div>

              <div className="space-y-3 text-neutral-300">
                <p><strong className="text-neutral-500">ATTACK CLASSIFICATION:</strong> <span className="text-red-400 font-bold">{selectedIncident.status}</span></p>
                <p><strong className="text-neutral-500">ANOMALY SCORE:</strong> <span className="text-white font-bold">{selectedIncident.score.toFixed(2)}</span></p>
                <p><strong className="text-neutral-500">ORIGIN LAYER (IP):</strong> <span className="text-white font-bold">{selectedIncident.origin || 'LOCAL_NIC'}</span></p>
                <p><strong className="text-neutral-500">INGESTION VELOCITY:</strong> <span className="text-white font-bold">{selectedIncident.currentRate || 1} packets/sec</span></p>
                
                <div className="border-t border-neutral-800 pt-3 mt-3">
                  <span className="text-neutral-500 block mb-2 font-bold">🤖 COGNITIVE INCIDENT REPORT:</span>
                  <div className="bg-[#0f0a0b] p-3 rounded-lg border-l-4 border-red-500 text-[11px] space-y-2.5">
                    {(selectedIncident.aiAnalysis || '').split('\n').map((line, i) => (
                      <p key={i} className={i === 1 ? 'text-amber-400 font-semibold' : 'text-neutral-300'}>
                        {line}
                      </p>
                    ))}
                  </div>
                </div>

                <p className="mt-3"><strong className="text-neutral-500">RAW METRIC PAYLOAD:</strong></p>
                <pre className="bg-black/50 border border-neutral-800 p-3 rounded-lg text-red-400 max-h-32 overflow-y-auto whitespace-pre-wrap break-all text-[11px]">
                  {selectedIncident.payloadPreview}
                </pre>
              </div>

              <button
                onClick={() => setSelectedIncident(null)}
                className="mt-6 w-full py-3 bg-red-600 hover:bg-red-700 active:scale-95 text-white font-bold rounded-xl transition-all cursor-pointer shadow-lg shadow-red-950/50"
              >
                DISMISS AND CLOSE RADAR
              </button>
            </motion.div>
          </motion.div>
        )}
      </AnimatePresence>

    </div>
  );
}
