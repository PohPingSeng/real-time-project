package com.techno.producer.service;

import com.techno.producer.model.VideoData;
import com.techno.producer.model.YoutubeData;
import com.techno.producer.repository.VideoDataRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class VideoDataService {

    private static final Logger log = LoggerFactory.getLogger(VideoDataService.class);

    private final VideoDataRepository videoDataRepository;
    private final YoutubeApiService youtubeApiService;
    private final KafkaProducerService kafkaProducerService;
    private final WebSocketService webSocketService;

    // Map to store the last known comment count for each video
    private final Map<String, Long> lastCommentCountMap = new HashMap<>();
    // Map to store the last known comments for each video
    private final Map<String, Set<String>> lastCommentsMap = new HashMap<>();
    // Map to store the last known like count for each video
    private final Map<String, Long> lastLikeCountMap = new HashMap<>();
    // Map to store the last known video count for each video
    private final Map<String, Long> lastVideoCountMap = new HashMap<>();
    // Map to store the last known subscriber count for each video
    private final Map<String, Long> lastSubscriberCountMap = new HashMap<>();

    @Autowired
    public VideoDataService(VideoDataRepository videoDataRepository,
                           YoutubeApiService youtubeApiService,
                           KafkaProducerService kafkaProducerService,
                           WebSocketService webSocketService) {
        this.videoDataRepository = videoDataRepository;
        this.youtubeApiService = youtubeApiService;
        this.kafkaProducerService = kafkaProducerService;
        this.webSocketService = webSocketService;
        
        // Send initial stats when service starts
        sendStatsUpdate();
    }

    public VideoData saveVideoUrl(String videoUrl) {
        VideoData videoData = youtubeApiService.fetchVideoData(videoUrl);
        if (videoData != null) {
            // Set initial status as pending
            videoData.setProcessed(false);
            VideoData savedVideo = videoDataRepository.save(videoData);

            // Store initial counts
            lastCommentCountMap.put(savedVideo.getVideoId(), savedVideo.getCommentCount());
            lastLikeCountMap.put(savedVideo.getVideoId(), savedVideo.getLikeCount());
            lastVideoCountMap.put(savedVideo.getVideoId(), savedVideo.getVideoCount());
            lastSubscriberCountMap.put(savedVideo.getVideoId(), savedVideo.getSubscriberCount());

            // Convert list to set for easier comparison
            Set<String> commentSet = new HashSet<>();
            if (savedVideo.getComments() != null) {
                commentSet.addAll(savedVideo.getComments());
            }
            lastCommentsMap.put(savedVideo.getVideoId(), commentSet);

            // Convert VideoData to YoutubeData and send to Kafka
            YoutubeData youtubeData = convertToYoutubeData(savedVideo);
            kafkaProducerService.sendYoutubeData(youtubeData);
            
            // Send WebSocket update with video data
            Map<String, Object> videoDataMap = convertToMap(savedVideo);
            webSocketService.sendVideoUpdate(savedVideo.getVideoId(), videoDataMap);
            
            // Update stats and send via WebSocket
            sendStatsUpdate();

            // Mark as processed after sending to Kafka (simulate processing)
            new Thread(() -> {
                try {
                    Thread.sleep(3000); // Simulate processing time
                    savedVideo.setProcessed(true);
                    videoDataRepository.save(savedVideo);
                    log.info("Video {} marked as processed", savedVideo.getVideoId());
                    
                    // Send WebSocket update with processed status
                    Map<String, Object> updatedVideoData = convertToMap(savedVideo);
                    webSocketService.sendVideoUpdate(savedVideo.getVideoId(), updatedVideoData);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }).start();

            return savedVideo;
        }
        return null;
    }

    private YoutubeData convertToYoutubeData(VideoData videoData) {
        return new YoutubeData(
            videoData.getVideoId(),
            videoData.getVideoTitle(),
            videoData.getChannelName(),
            videoData.getSubscriberCount(),
            videoData.getVideoCount(),
            videoData.getCommentCount(),
            videoData.getLikeCount(),
            videoData.getComments()
        );
    }
    
    private Map<String, Object> convertToMap(VideoData videoData) {
        Map<String, Object> map = new HashMap<>();
        map.put("videoId", videoData.getVideoId());
        map.put("videoTitle", videoData.getVideoTitle());
        map.put("channelName", videoData.getChannelName());
        map.put("videoUrl", videoData.getVideoUrl());
        map.put("subscriberCount", videoData.getSubscriberCount());
        map.put("videoCount", videoData.getVideoCount());
        map.put("commentCount", videoData.getCommentCount());
        map.put("likeCount", videoData.getLikeCount());
        map.put("processed", videoData.isProcessed());
        map.put("timestamp", System.currentTimeMillis());
        return map;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.delay}")
    public void processVideos() {
        log.info("Starting scheduled video data check for updates");
        List<VideoData> videos = videoDataRepository.findAll();
        boolean hasUpdates = false;

        for (VideoData video : videos) {
            VideoData updatedVideo = youtubeApiService.fetchVideoData(video.getVideoUrl());
            if (updatedVideo != null) {
                String videoId = video.getVideoId();
                boolean videoHasChanges = false;

                // Check for changes in all metrics
                long prevCommentCount = lastCommentCountMap.getOrDefault(videoId, 0L);
                long prevLikeCount = lastLikeCountMap.getOrDefault(videoId, 0L);
                long prevVideoCount = lastVideoCountMap.getOrDefault(videoId, 0L);
                long prevSubscriberCount = lastSubscriberCountMap.getOrDefault(videoId, 0L);
                
                // Check if any metrics have changed
                if (updatedVideo.getCommentCount() != prevCommentCount) {
                    log.info("Comment count changed for video {}: {} -> {}", 
                            videoId, prevCommentCount, updatedVideo.getCommentCount());
                    videoHasChanges = true;
                }
                
                if (updatedVideo.getLikeCount() != prevLikeCount) {
                    log.info("Like count changed for video {}: {} -> {}", 
                            videoId, prevLikeCount, updatedVideo.getLikeCount());
                    videoHasChanges = true;
                }
                
                if (updatedVideo.getVideoCount() != prevVideoCount) {
                    log.info("Video count changed for video {}: {} -> {}", 
                            videoId, prevVideoCount, updatedVideo.getVideoCount());
                    videoHasChanges = true;
                }
                
                if (updatedVideo.getSubscriberCount() != prevSubscriberCount) {
                    log.info("Subscriber count changed for video {}: {} -> {}", 
                            videoId, prevSubscriberCount, updatedVideo.getSubscriberCount());
                    videoHasChanges = true;
                }

                // Check for new comments
                Set<String> previousComments = lastCommentsMap.getOrDefault(videoId, new HashSet<>());
                Set<String> currentComments = new HashSet<>();
                if (updatedVideo.getComments() != null) {
                    currentComments.addAll(updatedVideo.getComments());
                }

                if (currentComments.size() > previousComments.size()) {
                    // Find new comments that weren't in the previous set
                    Set<String> newComments = new HashSet<>(currentComments);
                    newComments.removeAll(previousComments);

                    if (!newComments.isEmpty()) {
                        videoHasChanges = true;
                        log.info("Found {} new comments for video: {}", newComments.size(), video.getVideoTitle());
                    }
                }

                // Save the updated video data
                videoDataRepository.save(updatedVideo);

                // Only send update if we have confirmed changes
                if (videoHasChanges) {
                    hasUpdates = true;
                    
                    // Update our tracking maps with the new data
                    lastCommentCountMap.put(videoId, updatedVideo.getCommentCount());
                    lastLikeCountMap.put(videoId, updatedVideo.getLikeCount());
                    lastVideoCountMap.put(videoId, updatedVideo.getVideoCount());
                    lastSubscriberCountMap.put(videoId, updatedVideo.getSubscriberCount());
                    lastCommentsMap.put(videoId, currentComments);

                    // Convert VideoData to YoutubeData and send to Kafka
                    YoutubeData youtubeData = convertToYoutubeData(updatedVideo);
                    kafkaProducerService.sendYoutubeData(youtubeData);

                    // Send WebSocket update with video data
                    Map<String, Object> videoDataMap = convertToMap(updatedVideo);
                    webSocketService.sendVideoUpdate(updatedVideo.getVideoId(), videoDataMap);

                    log.info("Sent updated YouTube data to Kafka for video: {}", updatedVideo.getVideoTitle());
                }
            }
        }
        
        // If any videos were updated, update the stats
        if (hasUpdates) {
            sendStatsUpdate();
        }
    }
    
    /**
     * Calculate and send stats update via WebSocket
     */
    public void sendStatsUpdate() {
        List<VideoData> videos = videoDataRepository.findAll();
        
        // Calculate total stats
        long totalSubscribers = 0;
        long totalVideos = 0;
        long totalComments = 0;
        long totalLikes = 0;
        
        for (VideoData video : videos) {
            totalSubscribers += video.getSubscriberCount();
            totalVideos += video.getVideoCount();
            totalComments += video.getCommentCount();
            totalLikes += video.getLikeCount();
        }
        
        // Create stats map
        Map<String, Object> stats = new HashMap<>();
        stats.put("subscriberCount", totalSubscribers);
        stats.put("videoCount", totalVideos);
        stats.put("commentCount", totalComments);
        stats.put("likeCount", totalLikes);
        stats.put("timestamp", System.currentTimeMillis());
        
        // Send via WebSocket
        webSocketService.sendStatsUpdate(stats);
        
        log.debug("Sent stats update via WebSocket: subscribers={}, videos={}, comments={}, likes={}",
                totalSubscribers, totalVideos, totalComments, totalLikes);
    }

    public List<VideoData> getAllVideos() {
        return videoDataRepository.findAll();
    }
    
    public Optional<VideoData> getVideoById(String videoId) {
        return videoDataRepository.findById(videoId);
    }
    
    public void deleteVideoById(String videoId) {
        videoDataRepository.deleteById(videoId);
        
        // Clean up our tracking maps
        lastCommentCountMap.remove(videoId);
        lastCommentsMap.remove(videoId);
        lastLikeCountMap.remove(videoId);
        lastVideoCountMap.remove(videoId);
        lastSubscriberCountMap.remove(videoId);
        
        // Send WebSocket update for deletion
        Map<String, Object> deleteEvent = new HashMap<>();
        deleteEvent.put("videoId", videoId);
        deleteEvent.put("deleted", true);
        deleteEvent.put("timestamp", System.currentTimeMillis());
        webSocketService.sendVideoUpdate(videoId, deleteEvent);
        
        // Update stats after deletion
        sendStatsUpdate();
    }

    public void deleteAllVideos() {
        videoDataRepository.deleteAll();
        
        // Clean up our tracking maps
        lastCommentCountMap.clear();
        lastCommentsMap.clear();
        lastLikeCountMap.clear();
        lastVideoCountMap.clear();
        lastSubscriberCountMap.clear();
        
        // Send WebSocket update for all videos deleted
        Map<String, Object> clearEvent = new HashMap<>();
        clearEvent.put("clearAll", true);
        clearEvent.put("timestamp", System.currentTimeMillis());
        webSocketService.sendMessage("/topic/videos/clear", clearEvent);
        
        // Update stats after deletion
        sendStatsUpdate();
    }
    
    /**
     * Get current stats as a map
     */
    public Map<String, Object> getStats() {
        List<VideoData> videos = videoDataRepository.findAll();
        
        // Calculate total stats
        long totalSubscribers = 0;
        long totalVideos = 0;
        long totalComments = 0;
        long totalLikes = 0;
        
        for (VideoData video : videos) {
            totalSubscribers += video.getSubscriberCount();
            totalVideos += video.getVideoCount();
            totalComments += video.getCommentCount();
            totalLikes += video.getLikeCount();
        }
        
        // Create stats map
        Map<String, Object> stats = new HashMap<>();
        stats.put("subscriberCount", totalSubscribers);
        stats.put("videoCount", totalVideos);
        stats.put("commentCount", totalComments);
        stats.put("likeCount", totalLikes);
        stats.put("timestamp", System.currentTimeMillis());
        
        return stats;
    }
}