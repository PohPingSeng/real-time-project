package com.techno.consumer.kafka;

import com.techno.consumer.model.YoutubeData;
import com.techno.consumer.service.AnalyticsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class KafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumer.class);

    private final AnalyticsService analyticsService;

    @Autowired
    public KafkaConsumer(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @KafkaListener(topics = "${app.kafka.topic.youtube-data}", groupId = "${spring.kafka.consumer.group-id}")
    public void listen(YoutubeData youtubeData) {
        if (youtubeData.getComments() == null || youtubeData.getComments().isEmpty()) {
            log.info("Received YouTube data with no comments for video: {}", youtubeData.getVideoTitle());
            return;
        }

        // Filter out comments with odd length (keep only even-length comments)
        List<String> evenLengthComments = new ArrayList<>();
        for (String comment : youtubeData.getComments()) {
            if (comment != null && comment.length() % 2 == 0) {
                evenLengthComments.add(comment);
            }
        }

        if (!evenLengthComments.isEmpty()) {
            log.info("Received YouTube data with {} even-length comments for video: {}",
                    evenLengthComments.size(), youtubeData.getVideoTitle());

            // Create a copy of the data with only even-length comments
            YoutubeData filteredData = new YoutubeData(
                    youtubeData.getVideoId(),
                    youtubeData.getVideoTitle(),
                    youtubeData.getChannelName(),
                    youtubeData.getSubscriberCount(),
                    youtubeData.getVideoCount(),
                    youtubeData.getCommentCount(),
                    youtubeData.getLikeCount(),
                    evenLengthComments
            );

            analyticsService.processYoutubeData(filteredData);
        } else {
            log.info("No even-length comments found for video: {}", youtubeData.getVideoTitle());
        }
    }

    @KafkaListener(
        topics = "${app.kafka.topic.youtube-deletion}",
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "stringKafkaListenerContainerFactory"
    )
    public void listenForDeletion(String videoId) {
        log.info("Received deletion event for video ID: {}", videoId);
        analyticsService.deleteVideoDataByVideoId(videoId);
    }
} 