package com.example.networkdetector.netty;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.DatagramPacket;
import io.netty.util.CharsetUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.example.networkdetector.service.AnomalyDetectionService;

public class UdpServerHandler extends SimpleChannelInboundHandler<DatagramPacket> {

    private static final Logger logger = LoggerFactory.getLogger(UdpServerHandler.class);
    private final AnomalyDetectionService anomalyDetectionService;

    public UdpServerHandler(AnomalyDetectionService anomalyDetectionService) {
        this.anomalyDetectionService = anomalyDetectionService;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, DatagramPacket packet) throws Exception {
        String msg = packet.content().toString(CharsetUtil.UTF_8);
        logger.info("UDP received message: {} from {}", msg, packet.sender());
        
        boolean isThreat = anomalyDetectionService.isThreat(msg);
        String classification = isThreat ? "THREAT" : "SAFE";
        logger.info("UDP Message status: {}", classification);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        logger.error("UDP exception occurred", cause);
    }
}
