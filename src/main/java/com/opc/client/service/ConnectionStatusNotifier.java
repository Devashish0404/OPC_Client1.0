////package com.opc.client.service;
////
////import org.springframework.stereotype.Component;
////
////import com.opc.client.handler.OpcUaWebSocketHandler;
////
////import org.springframework.beans.factory.annotation.Autowired;
////import org.slf4j.Logger;
////import org.slf4j.LoggerFactory;
////
////import java.util.Map;
////import java.util.HashMap;
////
////@Component
////public class ConnectionStatusNotifier {
////    
////    private static final Logger logger = LoggerFactory.getLogger(ConnectionStatusNotifier.class);
////    
////    private final OpcUaWebSocketHandler webSocketHandler;
////    
////    @Autowired
////    public ConnectionStatusNotifier(OpcUaWebSocketHandler webSocketHandler) {
////        this.webSocketHandler = webSocketHandler;
////    }
////    
//////    /**
//////     * Notify connection status
//////     */
//////    public void notifyStatus(String serverId, String status, String message, 
//////                            boolean isSuccess, Map<String, Object> data) {
//////        try {
//////            if (webSocketHandler != null) {
//////                Map<String, Object> messageData = data != null ? new HashMap<>(data) : new HashMap<>();
//////                messageData.put("serverId", serverId);
//////                messageData.put("timestamp", System.currentTimeMillis());
//////                
//////                webSocketHandler.sendStatusUpdate(serverId, status, message, isSuccess, messageData);
//////            }
//////        } catch (Exception e) {
//////            logger.error("Failed to send status notification: {}", e.getMessage());
//////        }
//////    }
////    
////    /**
////     * MAIN METHOD - Ensures all notifications use consistent format
////     */
////    public void notifyStatus(String serverId, String status, String message, 
////                            boolean isSuccess, Map<String, Object> data) {
////        try {
////            if (webSocketHandler != null && webSocketHandler.isConnected()) {
////                // Ensure data map exists
////                Map<String, Object> messageData = data != null ? new HashMap<>(data) : new HashMap<>();
////                
////                // Add standard fields to ensure consistent format
////                messageData.put("serverId", serverId);
////                messageData.put("timestamp", System.currentTimeMillis());
////                
////                // Make sure event type is set (default if not provided)
////                if (!messageData.containsKey("event")) {
////                    messageData.put("event", "status_update");
////                }
////                
////                // Add type field for consistent JSON format
////                messageData.put("type", "CONNECTION_STATUS");
////                
////                // Call the webSocketHandler with all parameters
////                // This will merge the data properly
////                webSocketHandler.sendStatusUpdate(serverId, status, message, isSuccess, messageData);
////            }
////        } catch (Exception e) {
////            logger.error("Failed to send status notification: {}", e.getMessage());
////        }
////    }
////    
////    /**
////     * Connection started - enhanced to use consistent format
////     */
////    public void notifyConnecting(String serverId, String serverName, String endpointUrl) {
////        Map<String, Object> data = new HashMap<>();
////        data.put("serverName", serverName);
////        data.put("endpointUrl", endpointUrl);
////        data.put("event", "connection_started");
////        data.put("type", "CONNECTION_STATUS");
////        notifyStatus(serverId, "CONNECTING", "Connecting to server...", false, data);
////    }
////    
////    /**
////     * Connection successful
////     */
////    public void notifyConnected(String serverId, String serverName) {
////        Map<String, Object> data = new HashMap<>();
////        data.put("serverName", serverName);
////        data.put("event", "connection_success");
////        notifyStatus(serverId, "CONNECTED", "Connected successfully", true, data);
////    }
////    
////    /**
////     * Connection failed
////     */
////    public void notifyConnectionFailed(String serverId, String serverName, String error, int retryCount) {
////        Map<String, Object> data = new HashMap<>();
////        data.put("serverName", serverName);
////        data.put("error", error);
////        data.put("retryCount", retryCount);
////        data.put("event", "connection_failed");
////        notifyStatus(serverId, "ERROR", "Connection failed: " + error, false, data);
////    }
////    
////    /**
////     * Certificate error
////     */
////    public void notifyCertificateError(String serverId, String serverName, String error) {
////        Map<String, Object> data = new HashMap<>();
////        data.put("serverName", serverName);
////        data.put("error", error);
////        data.put("certificateError", true);
////        data.put("event", "certificate_error");
////        notifyStatus(serverId, "CERTIFICATE_ERROR", "Certificate error: " + error, false, data);
////    }
////    
////    /**
////     * Retry scheduled
////     */
////    public void notifyRetryScheduled(String serverId, int retryCount, int delaySeconds) {
////        Map<String, Object> data = new HashMap<>();
////        data.put("retryCount", retryCount);
////        data.put("delaySeconds", delaySeconds);
////        data.put("event", "retry_scheduled");
////        String message = String.format("Retry %d in %d seconds", retryCount, delaySeconds);
////        notifyStatus(serverId, "RETRY_SCHEDULED", message, false, data);
////    }
////}
//package com.opc.client.service;
//
//import org.springframework.stereotype.Component;
//
//import com.opc.client.config.OpcUaClientConfiguration.ServerInfo;
//import com.opc.client.handler.OpcUaWebSocketHandler;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//import java.util.Map;
//import java.util.HashMap;
//
//@Component
//public class ConnectionStatusNotifier {
//    
//    private static final Logger logger = LoggerFactory.getLogger(ConnectionStatusNotifier.class);
//    
//    private final OpcUaWebSocketHandler webSocketHandler;
//    
//    @Autowired
//    public ConnectionStatusNotifier(OpcUaWebSocketHandler webSocketHandler) {
//        this.webSocketHandler = webSocketHandler;
//    }
//    
//    /**
//     * Check if WebSocket is connected before sending any notifications
//     */
//    private boolean isWebSocketConnected() {
//        try {
//            return webSocketHandler != null && webSocketHandler.isConnected();
//        } catch (Exception e) {
//            logger.debug("Error checking WebSocket connection: {}", e.getMessage());
//            return false;
//        }
//    }
//    
//    /**
//     * Main notification method - checks WebSocket connection first
//     * Returns true if notification was sent, false if WebSocket not connected
//     */
//    public boolean notifyStatus(String serverId, String status, String message, 
//                               boolean isSuccess, Map<String, Object> data) {
//        // Check WebSocket connection first
//        if (!isWebSocketConnected()) {
//            logger.debug("WebSocket not connected, skipping notification for server: {}", serverId);
//            return false;
//        }
//        
//        try {
//            // Ensure data map exists
//            Map<String, Object> messageData = data != null ? new HashMap<>(data) : new HashMap<>();
//            
//            // Add standard fields for consistent format
//            messageData.put("serverId", serverId);
//            messageData.put("timestamp", System.currentTimeMillis());
//            messageData.put("type", "CONNECTION_STATUS");
//            
//            // Add "event" field with default if not present
//            if (!messageData.containsKey("event")) {
//                messageData.put("event", "status_update");
//            }
//            
//            // Send the notification
//            webSocketHandler.sendStatusUpdate(serverId, status, message, isSuccess, messageData);
//            
//            logger.debug("Notification sent for server {}: {} - {}", serverId, status, message);
//            return true;
//            
//        } catch (Exception e) {
//            logger.error("Failed to send status notification for server {}: {}", serverId, e.getMessage());
//            return false;
//        }
//    }
//    
//    /**
//     * Connection started
//     */
////    public boolean notifyConnecting(String serverId, String serverName, String endpointUrl) {
////        Map<String, Object> data = new HashMap<>();
////        data.put("serverName", serverName);
////        data.put("endpointUrl", endpointUrl);
////        data.put("event", "connection_started");
////        return notifyStatus(serverId, "CONNECTING", "Connecting to server...", false, data);
////    }
//    
//    /**
//     * Connection successful
//     */
//    public boolean notifyConnected(String serverId, ServerInfo serverInfo) {
//        Map<String, Object> data = new HashMap<>();
//        data.put("serverInfo", serverInfo);
//        data.put("serverName", serverInfo.getName());
//        data.put("event", "connection_success");
//        data.put("origin", serverInfo.getOrigin());
//        data.put("connectedAt", System.currentTimeMillis());
//        return notifyStatus(serverId, "CONNECTED", "Connected successfully", true, data);
//    }
//    
//    /**
//     * Connection failed
//     */
////    public boolean notifyConnectionFailed(String serverId, String serverName, String error, int retryCount) {
////        Map<String, Object> data = new HashMap<>();
////        data.put("serverName", serverName);
////        data.put("error", error);
////        data.put("retryCount", retryCount);
////        data.put("event", "connection_failed");
////        data.put("failedAt", System.currentTimeMillis());
////        return notifyStatus(serverId, "ERROR", "Connection failed: " + error, false, data);
////    }
//    
//    /**
//     * Certificate error
//     */
////    public boolean notifyCertificateError(String serverId, String serverName, String error) {
////        Map<String, Object> data = new HashMap<>();
////        data.put("serverName", serverName);
////        data.put("error", error);
////        data.put("certificateError", true);
////        data.put("event", "certificate_error");
////        data.put("helpMessage", "Please add server certificate to trusted certificates folder");
////        return notifyStatus(serverId, "CERTIFICATE_ERROR", "Certificate error: " + error, false, data);
////    }
//    
//    /**
//     * Retry scheduled
//     */
////    public boolean notifyRetryScheduled(String serverId, int retryCount, int delaySeconds) {
////        Map<String, Object> data = new HashMap<>();
////        data.put("retryCount", retryCount);
////        data.put("delaySeconds", delaySeconds);
////        data.put("event", "retry_scheduled");
////        data.put("retryAt", System.currentTimeMillis() + (delaySeconds * 1000L));
////        
////        String message = String.format("Retry %d in %d seconds", retryCount, delaySeconds);
////        return notifyStatus(serverId, "RETRY_SCHEDULED", message, false, data);
////    }
//    
//    /**
//     * Health check result
//     */
//    public boolean notifyHealthCheck(String serverId, String serverName, boolean isHealthy, String healthMessage) {
//        Map<String, Object> data = new HashMap<>();
//        data.put("serverName", serverName);
//        data.put("healthMessage", healthMessage);
//        data.put("event", "health_check");
//        data.put("healthStatus", isHealthy ? "HEALTHY" : "UNHEALTHY");
//        
//        String status = isHealthy ? "HEALTHY" : "UNHEALTHY";
//        return notifyStatus(serverId, status, healthMessage, isHealthy, data);
//    }
//    
//    /**
//     * Server disconnected
//     */
//    public boolean notifyDisconnected(String serverId, String serverName, String reason) {
//        Map<String, Object> data = new HashMap<>();
//        data.put("serverName", serverName);
//        data.put("event", "disconnected");
//        data.put("disconnectReason", reason);
//        data.put("disconnectedAt", System.currentTimeMillis());
//        
//        String message = "Server disconnected" + (reason != null ? ": " + reason : "");
//        return notifyStatus(serverId, "DISCONNECTED", message, false, data);
//    }
//    
//    /**
//     * Initial status when WebSocket connects
//     */
//    public boolean notifyInitialStatus(String serverId, String serverName, String endpointUrl, 
//                                      boolean isConnected, String status) {
//        Map<String, Object> data = new HashMap<>();
//        data.put("serverName", serverName);
//        data.put("endpointUrl", endpointUrl);
//        data.put("event", "initial_status");
//        data.put("connected", isConnected);
//        
//        String message = isConnected ? "Server is connected" : "Server is not connected";
//        return notifyStatus(serverId, status, message, isConnected, data);
//    }
//    
//    /**
//     * Max retries exceeded
//     */
//    public boolean notifyMaxRetriesExceeded(String serverId, String serverName, int retryCount, int maxRetries) {
//        Map<String, Object> data = new HashMap<>();
//        data.put("serverName", serverName);
//        data.put("retryCount", retryCount);
//        data.put("maxRetries", maxRetries);
//        data.put("event", "max_retries_exceeded");
//        
//        String message = String.format("Maximum retries (%d) exceeded", maxRetries);
//        return notifyStatus(serverId, "MAX_RETRIES_EXCEEDED", message, false, data);
//    }
//    
//    public boolean notifyConnecting(String serverId, ServerInfo serverInfo) {
//        Map<String, Object> data = new HashMap<>();
//        data.put("event", "connection_started");
//
//        // exact object from this backend
//        data.put("serverInfo", serverInfo);
//        data.put("origin", serverInfo.getOrigin());
//        data.put("identifier", serverInfo.getIdentifier());
//
//        return notifyStatus(serverId, "CONNECTING", "Connecting to server...", false, data);
//    }
//
//    public boolean notifyConnectionFailed(String serverId, ServerInfo serverInfo, String error, int retryCount) {
//        Map<String, Object> data = new HashMap<>();
//        data.put("event", "connection_failed");
//        data.put("error", error);
//        data.put("retryCount", retryCount);
//
//        // exact object from this backend
//        data.put("serverInfo", serverInfo);
//        data.put("origin", serverInfo.getOrigin());
//        data.put("identifier", serverInfo.getIdentifier());
//
//        return notifyStatus(serverId, "ERROR", "Connection failed: " + error, false, data);
//    }
//
//    public boolean notifyRetryScheduled(String serverId, ServerInfo serverInfo, int retryCount, int delaySeconds) {
//        Map<String, Object> data = new HashMap<>();
//        data.put("event", "retry_scheduled");
//        data.put("retryCount", retryCount);
//        data.put("delaySeconds", delaySeconds);
//
//        // exact object from this backend
//        data.put("serverInfo", serverInfo);
//        data.put("origin", serverInfo.getOrigin());
//        data.put("identifier", serverInfo.getIdentifier());
//
//        String message = String.format("Retry %d in %d seconds", retryCount, delaySeconds);
//        return notifyStatus(serverId, "RETRY_SCHEDULED", message, false, data);
//    }
//
//    public boolean notifyCertificateError(String serverId, ServerInfo serverInfo, String error) {
//        Map<String, Object> data = new HashMap<>();
//        data.put("event", "certificate_error");
//        data.put("certificateError", true);
//        data.put("error", error);
//
//        // exact object from this backend
//        data.put("serverInfo", serverInfo);
//        data.put("origin", serverInfo.getOrigin());
//        data.put("identifier", serverInfo.getIdentifier());
//
//        return notifyStatus(serverId, "CERTIFICATE_ERROR", "Certificate error: " + error, false, data);
//    }
//
//    
//    /**
//     * Check if WebSocket is currently connected (public method if needed by other components)
//     */
//    public boolean isConnected() {
//        return isWebSocketConnected();
//    }
//    
//    /**
//     * Bulk send initial status for multiple servers
//     * Call this from WebSocketHandler when connection is established
//     */
//    public void sendBulkInitialStatus(Map<String, Object> serversInfo) {
//        if (!isWebSocketConnected()) {
//            logger.debug("WebSocket not connected, skipping bulk initial status");
//            return;
//        }
//        
//        try {
//            // Create a bulk status message
//            Map<String, Object> data = new HashMap<>();
//            data.put("servers", serversInfo);
//            data.put("event", "bulk_initial_status");
//            data.put("timestamp", System.currentTimeMillis());
//            data.put("type", "CONNECTION_STATUS");
//            
//            // This would require a new method in WebSocketHandler for bulk messages
//            // For now, we'll log and handle individual notifications
//            logger.info("Preparing bulk status for {} servers", serversInfo.size());
//            
//        } catch (Exception e) {
//            logger.error("Failed to send bulk initial status: {}", e.getMessage());
//        }
//    }
//}

package com.opc.client.service;

import org.springframework.stereotype.Component;
import com.opc.client.config.OpcUaClientConfiguration.ServerInfo;
import com.opc.client.handler.OpcUaWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import jakarta.annotation.PreDestroy;

import java.util.Map;
import java.util.HashMap;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class ConnectionStatusNotifier {
    
    private static final Logger logger = LoggerFactory.getLogger(ConnectionStatusNotifier.class);
    
    private final OpcUaWebSocketHandler webSocketHandler;
    
    // Queue for storing notifications
    private final Queue<NotificationTask> notificationQueue = new ConcurrentLinkedQueue<>();
    
    // Executor for processing the queue
    private final ScheduledExecutorService queueProcessor = Executors.newSingleThreadScheduledExecutor();
    
    // Lock for processing operations
    private final ReentrantLock processingLock = new ReentrantLock();
    
    // Processing state
    private final AtomicBoolean isProcessing = new AtomicBoolean(false);
    
    // Statistics
    private final AtomicInteger processedCount = new AtomicInteger(0);
    private final AtomicInteger failedCount = new AtomicInteger(0);
    
    // Configuration
    private static final int PROCESSING_INTERVAL_MS = 50; // Process queue every 50ms
    private static final int MAX_RETRY_ATTEMPTS = 3;
    private static final int MAX_QUEUE_SIZE = 1000; // Prevent memory issues
    
    @Autowired
    public ConnectionStatusNotifier(OpcUaWebSocketHandler webSocketHandler) {
        this.webSocketHandler = webSocketHandler;
        startQueueProcessor();
        logger.info("ConnectionStatusNotifier initialized with queue processing");
    }
    
    /**
     * Start the queue processor thread
     */
    private void startQueueProcessor() {
        queueProcessor.scheduleAtFixedRate(
            this::processQueue,
            0, // Initial delay
            PROCESSING_INTERVAL_MS,
            TimeUnit.MILLISECONDS
        );
        
        logger.debug("Queue processor started with interval {}ms", PROCESSING_INTERVAL_MS);
    }
    
    /**
     * Process the notification queue
     */
    private void processQueue() {
    	
    	// NEW: if WS not connected, don't consume tasks at all
    	if (!isWebSocketConnected()) {
    	    return;
    	}
    	
        // Skip if already processing or queue is empty
        if (isProcessing.get() || notificationQueue.isEmpty()) {
            return;
        }
        
        // Use lock to ensure only one thread processes at a time
        if (!processingLock.tryLock()) {
            return;
        }
        
        try {
            isProcessing.set(true);
            
            // Process up to 10 items per cycle to prevent long blocking
            int processedThisCycle = 0;
            final int MAX_PER_CYCLE = 10;
            
            while (processedThisCycle < MAX_PER_CYCLE && !notificationQueue.isEmpty()) {
                NotificationTask task = notificationQueue.poll();
                
                long now = System.currentTimeMillis();
                if (task.retryAt > now) {
                    // not due yet, put it back and stop this cycle
                    notificationQueue.offer(task);
                    break;
                }
                
                if (task != null) {
                    processTask(task);
                    processedThisCycle++;
                }
            }
            
            // Log queue size periodically
            int queueSize = notificationQueue.size();
            if (queueSize > 50) {
                logger.warn("Notification queue size is growing: {}", queueSize);
            }
            
        } catch (Exception e) {
            logger.error("Error processing notification queue: {}", e.getMessage(), e);
        } finally {
            isProcessing.set(false);
            processingLock.unlock();
        }
    }
    
    /**
     * Process a single notification task
     */
    private void processTask(NotificationTask task) {
        try {
            // Check WebSocket connection before attempting to send
//            if (!isWebSocketConnected()) {
//                // Requeue the task with retry logic
//                handleFailedTask(task, "WebSocket not connected");
//                return;
//            }
        	
        	if (!isWebSocketConnected()) {
        	    // NEW: WS is down = system not ready, not a "failed attempt"
        	    task.retryAt = System.currentTimeMillis() + 1000; // retry after 1s
        	    if (notificationQueue.size() < MAX_QUEUE_SIZE) {
        	        notificationQueue.offer(task);
        	    }
        	    return;
        	}
            
            // Prepare the message data
            Map<String, Object> messageData = prepareMessageData(task);
            
            // Send the notification
            webSocketHandler.sendStatusUpdate(
                task.serverId,
                task.status,
                task.message,
                task.isSuccess,
                messageData
            );
            
            processedCount.incrementAndGet();
            logger.debug("Notification sent for server {}: {}", task.serverId, task.status);
            
        } catch (Exception e) {
            handleFailedTask(task, e.getMessage());
        }
    }
    
    /**
     * Prepare message data with standard fields
     */
    private Map<String, Object> prepareMessageData(NotificationTask task) {
        Map<String, Object> messageData = new HashMap<>();
        
        // Add all task data
        if (task.data != null) {
            messageData.putAll(task.data);
        }
        
        // Add standard fields
        messageData.put("serverId", task.serverId);
        messageData.put("timestamp", System.currentTimeMillis());
        messageData.put("type", "CONNECTION_STATUS");
        
        // Ensure event field exists
        if (!messageData.containsKey("event")) {
            messageData.put("event", "status_update");
        }
        
        // Add retry information if applicable
        if (task.retryCount > 0) {
            messageData.put("retryCount", task.retryCount);
        }
        
        return messageData;
    }
    
    /**
     * Handle failed notification task
     */
    private void handleFailedTask(NotificationTask task, String error) {
        failedCount.incrementAndGet();
        
        // Check if we should retry
        if (task.retryCount < MAX_RETRY_ATTEMPTS) {
            task.retryCount++;
            task.lastError = error;
            task.lastAttemptTime = System.currentTimeMillis();
            
            // Add delay before retry (exponential backoff)
            long delayMs = calculateRetryDelay(task.retryCount);
            task.retryAt = System.currentTimeMillis() + delayMs;
            
            // Requeue for later retry
            if (notificationQueue.size() < MAX_QUEUE_SIZE) {
                notificationQueue.offer(task);
                logger.debug("Notification requeued for retry {}: server {} - error: {}", 
                    task.retryCount, task.serverId, error);
            } else {
                logger.error("Queue full, dropping notification for server: {}", task.serverId);
            }
        } else {
            logger.error("Max retries exceeded for notification: server {} - {}", 
                task.serverId, error);
        }
    }
    
    /**
     * Calculate retry delay with exponential backoff
     */
    private long calculateRetryDelay(int retryCount) {
        return Math.min(5000, 100 * (long) Math.pow(2, retryCount)); // Max 5 seconds
    }
    
    /**
     * Check if WebSocket is connected before sending any notifications
     */
    private boolean isWebSocketConnected() {
        try {
            return webSocketHandler != null && webSocketHandler.isConnected();
        } catch (Exception e) {
            logger.debug("Error checking WebSocket connection: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * Main notification method - queues the notification for processing
     * Returns true if notification was queued, false if queue is full
     */
    public boolean notifyStatus(String serverId, String status, String message, 
                               boolean isSuccess, Map<String, Object> data) {
        // Check queue size limit
        if (notificationQueue.size() >= MAX_QUEUE_SIZE) {
            logger.warn("Notification queue full, dropping notification for server: {}", serverId);
            return false;
        }
        
        try {
            // Create notification task
            NotificationTask task = new NotificationTask(serverId, status, message, isSuccess, data);
            
            // Add to queue
            boolean queued = notificationQueue.offer(task);
            
            if (queued) {
                logger.debug("Notification queued for server {}: {}", serverId, status);
            }
            
            return queued;
            
        } catch (Exception e) {
            logger.error("Failed to queue notification for server {}: {}", serverId, e.getMessage());
            return false;
        }
    }
    
    // ========== Specific Notification Methods ==========
    
    /**
     * Connection started
     */
    public boolean notifyConnecting(String serverId, ServerInfo serverInfo) {
        Map<String, Object> data = new HashMap<>();
        data.put("event", "connection_started");
        data.put("serverInfo", serverInfo);
        data.put("origin", serverInfo.getOrigin());
        data.put("identifier", serverInfo.getIdentifier());
        return notifyStatus(serverId, "CONNECTING", "Connecting to server...", false, data);
    }
    
    /**
     * Connection successful
     */
    public boolean notifyConnected(String serverId, ServerInfo serverInfo) {
        Map<String, Object> data = new HashMap<>();
        data.put("event", "connection_success");
        data.put("serverInfo", serverInfo);
        data.put("serverName", serverInfo.getName());
        data.put("origin", serverInfo.getOrigin());
        data.put("connectedAt", System.currentTimeMillis());
        return notifyStatus(serverId, "CONNECTED", "Connected successfully", true, data);
    }
    
    /**
     * Connection failed
     */
    public boolean notifyConnectionFailed(String serverId, ServerInfo serverInfo, String error, int retryCount) {
        Map<String, Object> data = new HashMap<>();
        data.put("event", "connection_failed");
        data.put("error", error);
        data.put("retryCount", retryCount);
        data.put("serverInfo", serverInfo);
        data.put("origin", serverInfo.getOrigin());
        data.put("identifier", serverInfo.getIdentifier());
        return notifyStatus(serverId, "ERROR", "Connection failed: " + error, false, data);
    }
    
    /**
     * Certificate error
     */
    public boolean notifyCertificateError(String serverId, ServerInfo serverInfo, String error) {
        Map<String, Object> data = new HashMap<>();
        data.put("event", "certificate_error");
        data.put("certificateError", true);
        data.put("error", error);
        data.put("serverInfo", serverInfo);
        data.put("origin", serverInfo.getOrigin());
        data.put("identifier", serverInfo.getIdentifier());
        return notifyStatus(serverId, "CERTIFICATE_ERROR", "Certificate error: " + error, false, data);
    }
    
    /**
     * Retry scheduled
     */
    public boolean notifyRetryScheduled(String serverId, ServerInfo serverInfo, int retryCount, int delaySeconds) {
        Map<String, Object> data = new HashMap<>();
        data.put("event", "retry_scheduled");
        data.put("retryCount", retryCount);
        data.put("delaySeconds", delaySeconds);
        data.put("serverInfo", serverInfo);
        data.put("origin", serverInfo.getOrigin());
        data.put("identifier", serverInfo.getIdentifier());
        data.put("retryAt", System.currentTimeMillis() + (delaySeconds * 1000L));
        
        String message = String.format("Retry %d in %d seconds", retryCount, delaySeconds);
        return notifyStatus(serverId, "RETRY_SCHEDULED", message, false, data);
    }
    
    /**
     * Health check result
     */
    public boolean notifyHealthCheck(String serverId, String serverName, boolean isHealthy, String healthMessage) {
        Map<String, Object> data = new HashMap<>();
        data.put("serverName", serverName);
        data.put("healthMessage", healthMessage);
        data.put("event", "health_check");
        data.put("healthStatus", isHealthy ? "HEALTHY" : "UNHEALTHY");
        
        String status = isHealthy ? "HEALTHY" : "UNHEALTHY";
        return notifyStatus(serverId, status, healthMessage, isHealthy, data);
    }
    
    /**
     * Server disconnected
     */
    public boolean notifyDisconnected(String serverId, String serverName, String reason) {
        Map<String, Object> data = new HashMap<>();
        data.put("serverName", serverName);
        data.put("event", "disconnected");
        data.put("disconnectReason", reason);
        data.put("disconnectedAt", System.currentTimeMillis());
        
        String message = "Server disconnected" + (reason != null ? ": " + reason : "");
        return notifyStatus(serverId, "DISCONNECTED", message, false, data);
    }
    
    /**
     * Initial status when WebSocket connects
     */
    public boolean notifyInitialStatus(String serverId, String serverName, String endpointUrl, 
                                      boolean isConnected, String status) {
        Map<String, Object> data = new HashMap<>();
        data.put("serverName", serverName);
        data.put("endpointUrl", endpointUrl);
        data.put("event", "initial_status");
        data.put("connected", isConnected);
        
        String message = isConnected ? "Server is connected" : "Server is not connected";
        return notifyStatus(serverId, status, message, isConnected, data);
    }
    
    /**
     * Max retries exceeded
     */
    public boolean notifyMaxRetriesExceeded(String serverId, String serverName, int retryCount, int maxRetries) {
        Map<String, Object> data = new HashMap<>();
        data.put("serverName", serverName);
        data.put("retryCount", retryCount);
        data.put("maxRetries", maxRetries);
        data.put("event", "max_retries_exceeded");
        
        String message = String.format("Maximum retries (%d) exceeded", maxRetries);
        return notifyStatus(serverId, "MAX_RETRIES_EXCEEDED", message, false, data);
    }
    
    /**
     * Check if WebSocket is currently connected
     */
    public boolean isConnected() {
        return isWebSocketConnected();
    }
    
    /**
     * Get queue statistics
     */
    public Map<String, Object> getQueueStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("queueSize", notificationQueue.size());
        stats.put("processedCount", processedCount.get());
        stats.put("failedCount", failedCount.get());
        stats.put("isProcessing", isProcessing.get());
        stats.put("queueCapacity", MAX_QUEUE_SIZE);
        return stats;
    }
    
    /**
     * Clear the notification queue (useful for testing or reset scenarios)
     */
    public void clearQueue() {
        notificationQueue.clear();
        logger.info("Notification queue cleared");
    }
    
    /**
     * Flush all pending notifications (blocks until queue is empty)
     */
    public void flushQueue() {
        logger.info("Flushing notification queue (size: {})", notificationQueue.size());
        
        int attempts = 0;
        while (!notificationQueue.isEmpty() && attempts < 100) {
            try {
                Thread.sleep(100);
                attempts++;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        
        logger.info("Queue flush completed, remaining items: {}", notificationQueue.size());
    }
    
    /**
     * Notification task inner class
     */
    private static class NotificationTask {
        final String serverId;
        final String status;
        final String message;
        final boolean isSuccess;
        final Map<String, Object> data;
        
        // Retry information
        int retryCount = 0;
        String lastError;
        long lastAttemptTime;
        long retryAt;
        
        NotificationTask(String serverId, String status, String message, 
                        boolean isSuccess, Map<String, Object> data) {
            this.serverId = serverId;
            this.status = status;
            this.message = message;
            this.isSuccess = isSuccess;
            this.data = data != null ? new HashMap<>(data) : new HashMap<>();
            this.lastAttemptTime = System.currentTimeMillis();
        }
    }
    
    /**
     * Cleanup on shutdown
     */
    @PreDestroy
    public void shutdown() {
        try {
            // Stop processing new items
            queueProcessor.shutdown();
            
            // Try to flush remaining items with timeout
            if (!queueProcessor.awaitTermination(5, TimeUnit.SECONDS)) {
                queueProcessor.shutdownNow();
            }
            
            // Log final statistics
            logger.info("ConnectionStatusNotifier shutdown. Final stats: {}", getQueueStats());
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.warn("Shutdown interrupted");
            queueProcessor.shutdownNow();
        }
    }
    
    // AtomicInteger import if not already present
    // Add this import: import java.util.concurrent.atomic.AtomicInteger;
    // For completeness, here's the class definition:
//    private static class AtomicInteger {
//        private int value;
//        
//        public AtomicInteger() {
//            this(0);
//        }
//        
//        public AtomicInteger(int initialValue) {
//            value = initialValue;
//        }
//        
//        public synchronized int incrementAndGet() {
//            return ++value;
//        }
//        
//        public synchronized int get() {
//            return value;
//        }
//    }
}