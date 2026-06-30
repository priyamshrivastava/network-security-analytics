package com.example.networkdetector.netty;

import io.netty.bootstrap.Bootstrap;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioDatagramChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.LineBasedFrameDecoder;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.codec.string.StringEncoder;
import io.netty.util.CharsetUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.example.networkdetector.service.AnomalyDetectionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

@Component
public class NettyServerManager implements SmartLifecycle {

    private static final Logger logger = LoggerFactory.getLogger(NettyServerManager.class);
    private static final int PORT = 9999;

    private final AnomalyDetectionService anomalyDetectionService;
    private final EventLoopGroup bossGroup = new NioEventLoopGroup(1);
    private final EventLoopGroup workerGroup = new NioEventLoopGroup();
    private final EventLoopGroup udpGroup = new NioEventLoopGroup();

    private Channel tcpChannel;
    private Channel udpChannel;
    private boolean isRunning = false;

    @Autowired
    public NettyServerManager(AnomalyDetectionService anomalyDetectionService) {
        this.anomalyDetectionService = anomalyDetectionService;
    }

    @Override
    public void start() {
        logger.info("Starting Netty TCP and UDP servers on port {}", PORT);
        try {
            // 1. Configure and Bind TCP Server
            ServerBootstrap tcpBootstrap = new ServerBootstrap();
            tcpBootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ch.pipeline().addLast(
                                    new LineBasedFrameDecoder(1024, true, true),
                                    new StringDecoder(CharsetUtil.UTF_8),
                                    new StringEncoder(CharsetUtil.UTF_8),
                                    new TcpServerHandler(anomalyDetectionService)
                            );
                        }
                    })
                    .option(ChannelOption.SO_BACKLOG, 128)
                    .childOption(ChannelOption.SO_KEEPALIVE, true);

            ChannelFuture tcpFuture = tcpBootstrap.bind(PORT).sync();
            tcpChannel = tcpFuture.channel();
            logger.info("Netty TCP server started successfully on port {}", PORT);

            // 2. Configure and Bind UDP Server
            Bootstrap udpBootstrap = new Bootstrap();
            udpBootstrap.group(udpGroup)
                    .channel(NioDatagramChannel.class)
                    .option(ChannelOption.SO_BROADCAST, true)
                    .handler(new UdpServerHandler(anomalyDetectionService));

            ChannelFuture udpFuture = udpBootstrap.bind(PORT).sync();
            udpChannel = udpFuture.channel();
            logger.info("Netty UDP server started successfully on port {}", PORT);

            isRunning = true;
        } catch (Exception e) {
            logger.error("Error starting Netty servers", e);
            stop();
        }
    }

    @Override
    public void stop() {
        logger.info("Stopping Netty servers...");
        try {
            if (tcpChannel != null) {
                tcpChannel.close().sync();
            }
        } catch (InterruptedException e) {
            logger.error("Error closing TCP channel", e);
            Thread.currentThread().interrupt();
        }

        try {
            if (udpChannel != null) {
                udpChannel.close().sync();
            }
        } catch (InterruptedException e) {
            logger.error("Error closing UDP channel", e);
            Thread.currentThread().interrupt();
        }

        bossGroup.shutdownGracefully();
        workerGroup.shutdownGracefully();
        udpGroup.shutdownGracefully();
        isRunning = false;
        logger.info("Netty servers stopped successfully.");
    }

    @Override
    public boolean isRunning() {
        return isRunning;
    }
}
