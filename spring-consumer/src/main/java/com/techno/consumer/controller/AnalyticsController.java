package com.techno.consumer.controller;

import com.techno.consumer.model.AnalyticsData;
import com.techno.consumer.model.YoutubeData;
import com.techno.consumer.service.AnalyticsService;
import com.techno.consumer.service.WebSocketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Controller
public class AnalyticsController {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsController.class);

    private final AnalyticsService analyticsService;
    private final WebSocketService webSocketService;

    @Autowired
    public AnalyticsController(AnalyticsService analyticsService, WebSocketService webSocketService) {
        this.analyticsService = analyticsService;
        this.webSocketService = webSocketService;
    }

    @GetMapping("/")
    public String index(Model model) {
        try {
            model.addAttribute("analytics", analyticsService.getAnalyticsData());
            model.addAttribute("processedVideos", analyticsService.getAllProcessedVideos());
            return "index";
        } catch (Exception e) {
            log.error("Error loading index page: {}", e.getMessage(), e);
            model.addAttribute("error", "Error loading analytics data: " + e.getMessage());
            model.addAttribute("analytics", new AnalyticsData());
            model.addAttribute("processedVideos", Collections.emptyList());
            return "index";
        }
    }

    @GetMapping("/api/analytics")
    @ResponseBody
    public ResponseEntity<AnalyticsData> getAnalytics() {
        try {
            AnalyticsData data = analyticsService.getAnalyticsData();
            
            // Send WebSocket update to ensure UI is synchronized
            Map<String, Object> dashboardData = createDashboardData();
            webSocketService.sendDashboardUpdate(dashboardData);
            
            return ResponseEntity.ok(data);
        } catch (Exception e) {
            log.error("Error getting analytics data: {}", e.getMessage(), e);
            return ResponseEntity.status(500).build();
        }
    }

    @GetMapping("/api/videos/{videoId}")
    @ResponseBody
    public ResponseEntity<?> getVideoById(@PathVariable String videoId) {
        try {
            Optional<YoutubeData> videoData = analyticsService.getVideoById(videoId);
            
            if (videoData.isPresent()) {
                // Send WebSocket update to ensure UI is synchronized
                Map<String, Object> videoMap = convertToMap(videoData.get());
                webSocketService.sendVideoUpdate(videoId, videoMap);
                
                return ResponseEntity.ok(videoData.get());
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("Error getting video data for ID {}: {}", videoId, e.getMessage(), e);
            return ResponseEntity.status(500).build();
        }
    }

    @DeleteMapping("/api/analytics")
    @ResponseBody
    public ResponseEntity<Map<String, String>> deleteAllAnalytics() {
        try {
            analyticsService.deleteAllAnalytics();
            return ResponseEntity.ok(Map.of("message", "All analytics data deleted successfully", "status", "success"));
        } catch (Exception e) {
            log.error("Error deleting all analytics: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("message", "Failed to delete analytics data", "status", "error"));
        }
    }
    
    @DeleteMapping("/api/videos/{videoId}")
    @ResponseBody
    public ResponseEntity<Map<String, String>> deleteVideoById(@PathVariable String videoId) {
        try {
            analyticsService.deleteVideoDataByVideoId(videoId);
            return ResponseEntity.ok(Map.of("message", "Video data deleted successfully", "status", "success"));
        } catch (Exception e) {
            log.error("Error deleting video data for ID {}: {}", videoId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of(
                "message", "Failed to delete video data: " + e.getMessage(), 
                "status", "error"
            ));
        }
    }
    
    @ExceptionHandler(Exception.class)
    public String handleError(Exception ex, Model model) {
        log.error("Global error handler caught: {}", ex.getMessage(), ex);
        model.addAttribute("error", "An unexpected error occurred: " + ex.getMessage());
        model.addAttribute("analytics", new AnalyticsData());
        model.addAttribute("processedVideos", Collections.emptyList());
        return "index";
    }
    
    private Map<String, Object> convertToMap(YoutubeData data) {
        Map<String, Object> map = new HashMap<>();
        map.put("videoId", data.getVideoId());
        map.put("videoTitle", data.getVideoTitle());
        map.put("channelName", data.getChannelName());
        map.put("subscriberCount", data.getSubscriberCount());
        map.put("videoCount", data.getVideoCount());
        map.put("commentCount", data.getCommentCount());
        map.put("likeCount", data.getLikeCount());
        map.put("timestamp", System.currentTimeMillis());
        return map;
    }
    
    private Map<String, Object> createDashboardData() {
        AnalyticsData analyticsData = this.analyticsService.getAnalyticsData();
        Map<String, Object> data = new HashMap<>();
        
        // Add basic metrics
        data.put("totalVideosProcessed", analyticsData.getTotalVideosProcessed());
        data.put("averageSubscribers", analyticsData.getAverageSubscribers());
        data.put("averageVideos", analyticsData.getAverageVideos());
        data.put("averageComments", analyticsData.getAverageComments());
        data.put("averageLikes", analyticsData.getAverageLikes());
        
        // Add highest metrics data
        if (analyticsData.getHighestSubscribers() != null) {
            data.put("highestSubscribers", convertToMap(analyticsData.getHighestSubscribers()));
        }
        
        if (analyticsData.getHighestVideos() != null) {
            data.put("highestVideos", convertToMap(analyticsData.getHighestVideos()));
        }
        
        if (analyticsData.getHighestComments() != null) {
            data.put("highestComments", convertToMap(analyticsData.getHighestComments()));
        }
        
        if (analyticsData.getHighestLikes() != null) {
            data.put("highestLikes", convertToMap(analyticsData.getHighestLikes()));
        }
        
        // Add most active channels
        data.put("mostActiveChannels", analyticsData.getMostActiveChannels());
        
        // Add timestamp
        data.put("timestamp", System.currentTimeMillis());
        
        return data;
    }
}