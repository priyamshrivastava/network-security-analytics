package com.example.networkdetector.netty;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.example.networkdetector.service.AnomalyDetectionService;

public class TcpServerHandler extends SimpleChannelInboundHandler<String> {

    private static final Logger logger = LoggerFactory.getLogger(TcpServerHandler.class);
    private final AnomalyDetectionService anomalyDetectionService;

    public TcpServerHandler(AnomalyDetectionService anomalyDetectionService) {
        this.anomalyDetectionService = anomalyDetectionService;
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, String msg) throws Exception {
        logger.info("TCP received message: {}", msg);
        boolean isThreat = anomalyDetectionService.isThreat(msg);
        String classification = isThreat ? "THREAT" : "SAFE";
        ctx.writeAndFlush("Inference result: " + classification + "\n");
    }

    @Override
    public void channelActive(ChannelHandlerContext ctx) throws Exception {
        logger.info("TCP Client connected from: {}", ctx.channel().remoteAddress());
        ctx.writeAndFlush("Welcome to AI Network Detector TCP Server!\n");
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        logger.info("TCP Client disconnected: {}", ctx.channel().remoteAddress());
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        logger.error("TCP exception occurred", cause);
        ctx.close();
    }
}
