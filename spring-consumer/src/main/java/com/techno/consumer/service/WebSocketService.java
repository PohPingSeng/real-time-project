package com.techno.consumer.service;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

/**
 * Service for sending WebSocket messages to clients
 */
@Service
public class WebSocketService {
    private static final Logger logger = LoggerFactory.getLogger(WebSocketService.class);
    
    private final SimpMessagingTemplate messagingTemplate;
    private static final int MAX_RETRIES = 3;
    
    public WebSocketService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
        logger.info("WebSocketService initialized");
    }
    
    /**
     * Generic method to send a message to any WebSocket destination
     * 
     * @param destination The WebSocket destination/topic
     * @param data The data to send
     */
    public void sendMessage(String destination, Object data) {
        logger.debug("Sending message to {} via WebSocket", destination);
        AtomicInteger retryCount = new AtomicInteger(0);
        
        try {
            // Send message synchronously first to ensure immediate delivery
            messagingTemplate.convertAndSend(destination, data);
            logger.debug("Message to {} sent synchronously", destination);
            
            // Then also send asynchronously as backup with retry logic
            CompletableFuture.runAsync(() -> {
                sendWithRetry(destination, data, retryCount);
            });
        } catch (Exception e) {
            logger.error("Error sending WebSocket message to {}: {}", destination, e.getMessage());
            // Try async send if sync fails
            CompletableFuture.runAsync(() -> {
                sendWithRetry(destination, data, retryCount);
            });
        }
    }
    
    /**
     * Send message with retry logic
     */
    private void sendWithRetry(String destination, Object data, AtomicInteger retryCount) {
        try {
            messagingTemplate.convertAndSend(destination, data);
            logger.debug("Message to {} sent asynchronously", destination);
        } catch (MessagingException e) {
            if (retryCount.incrementAndGet() <= MAX_RETRIES) {
                logger.warn("Failed to send message to {}, retry attempt {}: {}", 
                    destination, retryCount.get(), e.getMessage());
                
                // Exponential backoff for retries
                try {
                    Thread.sleep(100 * (long) Math.pow(2, retryCount.get() - 1));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
                
                // Recursive retry
                sendWithRetry(destination, data, retryCount);
            } else {
                logger.error("Failed to send message to {} after {} attempts: {}", 
                    destination, MAX_RETRIES, e.getMessage());
            }
        }
    }
    
    /**
     * Send dashboard stats update to all connected clients
     * 
     * @param stats Map containing dashboard statistics
     */
    public void sendDashboardUpdate(Map<String, Object> stats) {
        logger.debug("Sending dashboard update via WebSocket");
        // Add timestamp if not present
        if (!stats.containsKey("timestamp")) {
            stats.put("timestamp", System.currentTimeMillis());
        }
        
        // Send to dashboard topic
        sendMessage("/topic/dashboard", stats);
    }
    
    /**
     * Send video update to all connected clients
     * 
     * @param videoId The video ID that was updated
     * @param data Map containing video data
     */
    public void sendVideoUpdate(String videoId, Map<String, Object> data) {
        logger.debug("Sending video update for {} via WebSocket", videoId);
        // Add timestamp if not present
        if (!data.containsKey("timestamp")) {
            data.put("timestamp", System.currentTimeMillis());
        }
        
        // Send to video-specific topic
        sendMessage("/topic/video/" + videoId, data);
        
        // Also send to the global videos topic to notify all clients
        sendMessage("/topic/videos", data);
    }
} 