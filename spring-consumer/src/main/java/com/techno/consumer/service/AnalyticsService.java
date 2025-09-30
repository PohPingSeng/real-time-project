package com.techno.consumer.service;

import com.techno.consumer.model.AnalyticsData;
import com.techno.consumer.model.YoutubeData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsService.class);

    private AnalyticsData analyticsData;
    private final List<YoutubeData> processedVideos = new CopyOnWriteArrayList<>();
    
    // Maps to track changes in metrics for each video
    private final Map<String, Long> lastSubscriberCounts = new HashMap<>();
    private final Map<String, Long> lastVideoCounts = new HashMap<>();
    private final Map<String, Long> lastCommentCounts = new HashMap<>();
    private final Map<String, Long> lastLikeCounts = new HashMap<>();
    
    private final WebSocketService webSocketService;

    @Autowired
    public AnalyticsService(WebSocketService webSocketService) {
        this.webSocketService = webSocketService;
        log.info("AnalyticsService initialized with WebSocket support");
    }

    @PostConstruct
    public void init() {
        analyticsData = new AnalyticsData();
        analyticsData.setMostActiveChannels(new ConcurrentHashMap<>());
    }

    public void processYoutubeData(YoutubeData youtubeData) {
        log.info("Processing YouTube data for video: {}", youtubeData.getVideoTitle());
        
        // Check for changes in metrics
        boolean hasChanges = detectChanges(youtubeData);
        
        // Update processed videos list
        updateProcessedVideos(youtubeData);
        
        // Update analytics
        boolean analyticsChanged = updateAnalytics(youtubeData);
        
        // Send WebSocket updates if changes detected
        if (hasChanges || analyticsChanged) {
            // Send video-specific update
            Map<String, Object> videoData = convertToMap(youtubeData);
            webSocketService.sendVideoUpdate(youtubeData.getVideoId(), videoData);
            
            // Send dashboard update
            Map<String, Object> dashboardData = createDashboardData();
            webSocketService.sendDashboardUpdate(dashboardData);
            
            log.info("Sent WebSocket updates for video: {}", youtubeData.getVideoTitle());
        }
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
    
    private boolean detectChanges(YoutubeData youtubeData) {
        String videoId = youtubeData.getVideoId();
        boolean hasChanges = false;
        
        // Check for subscriber count changes
        Long prevSubCount = lastSubscriberCounts.get(videoId);
        if (prevSubCount != null && prevSubCount != youtubeData.getSubscriberCount()) {
            log.info("Subscriber count changed for video {}: {} -> {}", 
                    videoId, prevSubCount, youtubeData.getSubscriberCount());
            hasChanges = true;
        }
        
        // Check for video count changes
        Long prevVideoCount = lastVideoCounts.get(videoId);
        if (prevVideoCount != null && prevVideoCount != youtubeData.getVideoCount()) {
            log.info("Video count changed for video {}: {} -> {}", 
                    videoId, prevVideoCount, youtubeData.getVideoCount());
            hasChanges = true;
        }
        
        // Check for comment count changes
        Long prevCommentCount = lastCommentCounts.get(videoId);
        if (prevCommentCount != null && prevCommentCount != youtubeData.getCommentCount()) {
            log.info("Comment count changed for video {}: {} -> {}", 
                    videoId, prevCommentCount, youtubeData.getCommentCount());
            hasChanges = true;
        }
        
        // Check for like count changes
        Long prevLikeCount = lastLikeCounts.get(videoId);
        if (prevLikeCount != null && prevLikeCount != youtubeData.getLikeCount()) {
            log.info("Like count changed for video {}: {} -> {}", 
                    videoId, prevLikeCount, youtubeData.getLikeCount());
            hasChanges = true;
        }
        
        // Update tracking maps
        lastSubscriberCounts.put(videoId, youtubeData.getSubscriberCount());
        lastVideoCounts.put(videoId, youtubeData.getVideoCount());
        lastCommentCounts.put(videoId, youtubeData.getCommentCount());
        lastLikeCounts.put(videoId, youtubeData.getLikeCount());
        
        return hasChanges;
    }
    
    private void updateProcessedVideos(YoutubeData youtubeData) {
        // Check if video already exists, if so update it, otherwise add it
        boolean exists = false;
        boolean updated = false;

        for (int i = 0; i < processedVideos.size(); i++) {
            if (processedVideos.get(i).getVideoId().equals(youtubeData.getVideoId())) {
                processedVideos.set(i, youtubeData);
                exists = true;
                updated = true;
                log.info("Updated existing video in processed videos: {}", youtubeData.getVideoTitle());
                break;
            }
        }

        if (!exists) {
            processedVideos.add(youtubeData);
            updated = true;
            log.info("Added new video to processed videos: {}", youtubeData.getVideoTitle());
        }
        
        // If the processed video list was updated, send a global update to refresh
        if (updated) {
            Map<String, Object> updateData = new HashMap<>();
            updateData.put("processedVideosUpdated", true);
            updateData.put("videoId", youtubeData.getVideoId());
            updateData.put("videoTitle", youtubeData.getVideoTitle());
            updateData.put("timestamp", System.currentTimeMillis());
            webSocketService.sendMessage("/topic/youtubeUpdates", updateData);
            log.info("Sent global update for processed videos change");
        }
    }

    private synchronized boolean updateAnalytics(YoutubeData youtubeData) {
        boolean analyticsChanged = false;
        
        // Update highest subscribers
        if (analyticsData.getHighestSubscribers() == null ||
                youtubeData.getSubscriberCount() > analyticsData.getHighestSubscribers().getSubscriberCount()) {
            analyticsData.setHighestSubscribers(youtubeData);
            analyticsChanged = true;
            log.info("New highest subscriber count: {} from {}", 
                    youtubeData.getSubscriberCount(), youtubeData.getChannelName());
        }

        // Update highest videos
        if (analyticsData.getHighestVideos() == null ||
                youtubeData.getVideoCount() > analyticsData.getHighestVideos().getVideoCount()) {
            analyticsData.setHighestVideos(youtubeData);
            analyticsChanged = true;
            log.info("New highest video count: {} from {}", 
                    youtubeData.getVideoCount(), youtubeData.getChannelName());
        }

        // Update highest comments
        if (analyticsData.getHighestComments() == null ||
                youtubeData.getCommentCount() > analyticsData.getHighestComments().getCommentCount()) {
            analyticsData.setHighestComments(youtubeData);
            analyticsChanged = true;
            log.info("New highest comment count: {} from {}", 
                    youtubeData.getCommentCount(), youtubeData.getChannelName());
        }

        // Update highest likes
        if (analyticsData.getHighestLikes() == null ||
                youtubeData.getLikeCount() > analyticsData.getHighestLikes().getLikeCount()) {
            analyticsData.setHighestLikes(youtubeData);
            analyticsChanged = true;
            log.info("New highest like count: {} from {}", 
                    youtubeData.getLikeCount(), youtubeData.getChannelName());
        }

        // Update most active channels
        String channelName = youtubeData.getChannelName();
        Map<String, Integer> channels = analyticsData.getMostActiveChannels();
        channels.put(channelName, channels.getOrDefault(channelName, 0) + 1);

        // Update averages
        int currentTotal = analyticsData.getTotalVideosProcessed();
        double newTotal = currentTotal + 1;

        analyticsData.setAverageSubscribers(
                (analyticsData.getAverageSubscribers() * currentTotal + youtubeData.getSubscriberCount()) / newTotal);

        analyticsData.setAverageVideos(
                (analyticsData.getAverageVideos() * currentTotal + youtubeData.getVideoCount()) / newTotal);

        analyticsData.setAverageComments(
                (analyticsData.getAverageComments() * currentTotal + youtubeData.getCommentCount()) / newTotal);

        analyticsData.setAverageLikes(
                (analyticsData.getAverageLikes() * currentTotal + youtubeData.getLikeCount()) / newTotal);

        analyticsData.setTotalVideosProcessed((int) newTotal);
        
        if (analyticsChanged) {
            log.info("Analytics data updated with new record values");
        }
        
        return analyticsChanged;
    }
    
    public List<YoutubeData> getAllProcessedVideos() {
        return new ArrayList<>(processedVideos);
    }
    
    public Optional<YoutubeData> getVideoById(String videoId) {
        return processedVideos.stream()
                .filter(video -> video.getVideoId().equals(videoId))
                .findFirst();
    }

    public AnalyticsData getAnalyticsData() {
        return analyticsData;
    }

    public synchronized void deleteAllAnalytics() {
        log.info("Deleting all analytics data");
        processedVideos.clear();
        
        // Clear tracking maps
        lastSubscriberCounts.clear();
        lastVideoCounts.clear();
        lastCommentCounts.clear();
        lastLikeCounts.clear();
        
        init(); // Reset analytics data to initial state
        
        // Send WebSocket update to notify clients
        Map<String, Object> dashboardData = createDashboardData();
        dashboardData.put("clearEvent", true);
        webSocketService.sendDashboardUpdate(dashboardData);
        
        log.info("Sent WebSocket update for analytics clear event");
    }

    public synchronized void deleteVideoDataByVideoId(String videoId) {
        log.info("Deleting video data for videoId: {}", videoId);

        // Remove from tracking maps
        lastSubscriberCounts.remove(videoId);
        lastVideoCounts.remove(videoId);
        lastCommentCounts.remove(videoId);
        lastLikeCounts.remove(videoId);
        
        // 1. Remove from processed videos
        List<YoutubeData> updatedList = processedVideos.stream()
                .filter(data -> !data.getVideoId().equals(videoId))
                .collect(Collectors.toList());

        // 2. Clear and add all remaining items
        processedVideos.clear();
        processedVideos.addAll(updatedList);

        // 3. Recalculate analytics
        recalculateAnalytics();
        
        // 4. Send WebSocket update
        Map<String, Object> deleteEvent = new HashMap<>();
        deleteEvent.put("videoId", videoId);
        deleteEvent.put("deleted", true);
        deleteEvent.put("timestamp", System.currentTimeMillis());
        webSocketService.sendVideoUpdate(videoId, deleteEvent);
        
        // 5. Send dashboard update
        Map<String, Object> dashboardData = createDashboardData();
        webSocketService.sendDashboardUpdate(dashboardData);
        
        log.info("Sent WebSocket updates for video deletion: {}", videoId);
    }

    private synchronized void recalculateAnalytics() {
        // Reset analytics
        init();

        // Reprocess all videos
        for (YoutubeData video : processedVideos) {
            updateAnalytics(video);
        }
        
        log.info("Analytics recalculated after video deletion");
    }
}