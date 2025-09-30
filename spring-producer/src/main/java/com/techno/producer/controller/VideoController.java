package com.techno.producer.controller;

import com.techno.producer.model.VideoData;
import com.techno.producer.service.KafkaProducerService;
import com.techno.producer.service.VideoDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Controller
public class VideoController {

    private static final Logger log = LoggerFactory.getLogger(VideoController.class);

    private final VideoDataService videoDataService;
    private final KafkaProducerService kafkaProducerService;

    @Value("${app.max-videos-allowed:5}")
    private int maxVideosAllowed;

    @Autowired
    public VideoController(VideoDataService videoDataService, KafkaProducerService kafkaProducerService) {
        this.videoDataService = videoDataService;
        this.kafkaProducerService = kafkaProducerService;
    }

    @GetMapping("/")
    public String index(Model model) {
        try {
            model.addAttribute("videos", videoDataService.getAllVideos());
            model.addAttribute("maxVideos", maxVideosAllowed);
            return "index";
        } catch (Exception e) {
            log.error("Error loading index page: {}", e.getMessage(), e);
            model.addAttribute("error", "Error loading videos: " + e.getMessage());
            model.addAttribute("videos", Collections.emptyList());
            model.addAttribute("maxVideos", maxVideosAllowed);
            return "index";
        }
    }

    @PostMapping("/api/videos")
    @ResponseBody
    public ResponseEntity<?> addVideo(@RequestBody Map<String, String> request) {
        try {
            // Check if we've reached the maximum number of videos allowed
            List<VideoData> currentVideos = videoDataService.getAllVideos();
            if (currentVideos.size() >= maxVideosAllowed) {
                return ResponseEntity.badRequest()
                    .body(Map.of(
                        "message", "Maximum limit of " + maxVideosAllowed + " videos reached. Please delete some videos before adding more.",
                        "status", "error"
                    ));
            }

            String videoUrl = request.get("videoUrl");
            VideoData savedVideo = videoDataService.saveVideoUrl(videoUrl);
            
            if (savedVideo != null) {
                return ResponseEntity.ok(savedVideo);
            } else {
                return ResponseEntity.badRequest()
                    .body(Map.of(
                        "message", "Invalid YouTube URL. Please enter a valid YouTube video URL.",
                        "status", "error"
                    ));
            }
        } catch (Exception e) {
            log.error("Error adding video: {}", e.getMessage(), e);
            return ResponseEntity.status(500)
                .body(Map.of(
                    "message", "Error adding video: " + e.getMessage(),
                    "status", "error"
                ));
        }
    }

    @GetMapping("/api/videos")
    @ResponseBody
    public ResponseEntity<List<VideoData>> getAllVideos() {
        try {
            return ResponseEntity.ok(videoDataService.getAllVideos());
        } catch (Exception e) {
            log.error("Error getting all videos: {}", e.getMessage(), e);
            return ResponseEntity.status(500).build();
        }
    }
    
    @GetMapping("/api/videos/{videoId}")
    @ResponseBody
    public ResponseEntity<?> getVideoById(@PathVariable String videoId) {
        try {
            Optional<VideoData> video = videoDataService.getVideoById(videoId);
            if (video.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(video.get());
        } catch (Exception e) {
            log.error("Error getting video by ID {}: {}", videoId, e.getMessage(), e);
            return ResponseEntity.status(500).build();
        }
    }
    
    @DeleteMapping("/api/videos/{videoId}")
    @ResponseBody
    public ResponseEntity<?> deleteVideo(@PathVariable String videoId) {
        try {
            Optional<VideoData> video = videoDataService.getVideoById(videoId);
            if (video.isEmpty()) {
                return ResponseEntity.notFound().build();
            }
            
            // Delete the video
            videoDataService.deleteVideoById(videoId);
            
            // Send deletion event to Kafka
            kafkaProducerService.sendVideoDeletionEvent(videoId);
            
            return ResponseEntity.ok(Map.of(
                "message", "Video deleted successfully", 
                "status", "success"
            ));
        } catch (Exception e) {
            log.error("Error deleting video {}: {}", videoId, e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of(
                "message", "Failed to delete video: " + e.getMessage(),
                "status", "error"
            ));
        }
    }

    @DeleteMapping("/api/videos")
    @ResponseBody
    public ResponseEntity<Map<String, String>> deleteAllVideos() {
        try {
            List<VideoData> allVideos = videoDataService.getAllVideos();
            
            // Delete all videos
            videoDataService.deleteAllVideos();
            
            // Send deletion events for all videos
            for (VideoData video : allVideos) {
                kafkaProducerService.sendVideoDeletionEvent(video.getVideoId());
            }
            
            return ResponseEntity.ok(Map.of("message", "All videos deleted successfully", "status", "success"));
        } catch (Exception e) {
            log.error("Error deleting all videos: {}", e.getMessage(), e);
            return ResponseEntity.status(500).body(Map.of("message", "Failed to delete videos: " + e.getMessage(), "status", "error"));
        }
    }

    @GetMapping("/api/videos/{videoId}/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getVideoStatus(@PathVariable String videoId) {
        try {
            List<VideoData> videos = videoDataService.getAllVideos();
            VideoData video = videos.stream()
                .filter(v -> v.getVideoId().equals(videoId))
                .findFirst()
                .orElse(null);

            if (video != null) {
                return ResponseEntity.ok(Map.of(
                    "videoId", video.getVideoId(),
                    "processed", video.isProcessed()
                ));
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            log.error("Error getting video status for ID {}: {}", videoId, e.getMessage(), e);
            return ResponseEntity.status(500).build();
        }
    }

    @GetMapping("/api/stats")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getStats() {
        try {
            Map<String, Object> stats = videoDataService.getStats();
            return ResponseEntity.ok(stats);
        } catch (Exception e) {
            log.error("Error getting stats: {}", e.getMessage(), e);
            return ResponseEntity.status(500).build();
        }
    }

    @GetMapping("/api/videos/health")
    @ResponseBody
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP", "service", "spring-producer"));
    }
    
    @ExceptionHandler(Exception.class)
    public String handleError(Exception ex, Model model) {
        log.error("Global error handler caught: {}", ex.getMessage(), ex);
        model.addAttribute("error", "An unexpected error occurred: " + ex.getMessage());
        model.addAttribute("videos", Collections.emptyList());
        model.addAttribute("maxVideos", maxVideosAllowed);
        return "index";
    }
}