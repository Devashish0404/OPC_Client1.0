package com.opc.client.config;


import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import com.opc.client.handler.OpcUaWebSocketHandler;
//import com.opc.client.handler.WebSocketHandler;


@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

//    private final WebSocketHandler WebSocketHandler;
//
//    public WebSocketConfig(WebSocketHandler WebSocketHandler) {
//        this.WebSocketHandler = WebSocketHandler;
//    }
//
//    @Override
//    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
//        // WebSocket endpoint: ws://localhost:8080/ws/opcClient
//        registry.addHandler(WebSocketHandler, "/ws/opcClient")
//                .setAllowedOrigins("*");
//    }
	private final OpcUaWebSocketHandler opcUaWebSocketHandler;

    public WebSocketConfig(OpcUaWebSocketHandler opcUaWebSocketHandler) {
        this.opcUaWebSocketHandler = opcUaWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
    	// WebSocket endpoint: ws://localhost:8080/ws/opcClient
        registry.addHandler(opcUaWebSocketHandler, "/ws/opcClient")
                .setAllowedOrigins("*");
    }
}
