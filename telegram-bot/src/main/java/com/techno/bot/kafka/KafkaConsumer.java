package com.techno.bot.kafka;

import com.techno.bot.model.YoutubeData;
import com.techno.bot.service.YouTubeDataBot;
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

    private final YouTubeDataBot youTubeDataBot;

    @Autowired
    public KafkaConsumer(YouTubeDataBot youTubeDataBot) {
        this.youTubeDataBot = youTubeDataBot;
    }

    @KafkaListener(topics = "${app.kafka.topic.youtube-data}", groupId = "${spring.kafka.consumer.group-id}")
    public void listen(YoutubeData youtubeData) {
        log.info("=== TELEGRAM BOT KAFKA CONSUMER ===");
        log.info("Received YouTube data for video: {}", youtubeData != null ? youtubeData.getVideoTitle() : "NULL");

        if (youtubeData == null) {
            log.error("Received NULL YoutubeData!");
            return;
        }

        if (youtubeData.getComments() == null || youtubeData.getComments().isEmpty()) {
            log.info("Received YouTube data with no comments for video: {}", youtubeData.getVideoTitle());
            return;
        }

        log.info("Total comments received: {}", youtubeData.getComments().size());

        // Log all comments with their lengths
        for (int i = 0; i < youtubeData.getComments().size(); i++) {
            String comment = youtubeData.getComments().get(i);
            log.info("Comment {}: '{}' - Length: {} - {}",
                    i + 1,
                    comment,
                    comment.length(),
                    comment.length() % 2 == 0 ? "EVEN" : "ODD");
        }

        // Filter out comments with even length (keep only odd-length comments)
        List<String> oddLengthComments = new ArrayList<>();
        for (String comment : youtubeData.getComments()) {
            if (comment != null && comment.length() % 2 != 0) {
                oddLengthComments.add(comment);
                log.info("Added odd-length comment: '{}' (length: {})", comment, comment.length());
            }
        }

        if (!oddLengthComments.isEmpty()) {
            log.info("Found {} odd-length comments for video: {}", oddLengthComments.size(), youtubeData.getVideoTitle());

            // Create a copy of the data with only odd-length comments
            YoutubeData filteredData = new YoutubeData(
                    youtubeData.getVideoId(),
                    youtubeData.getVideoTitle(),
                    youtubeData.getChannelName(),
                    youtubeData.getSubscriberCount(),
                    youtubeData.getVideoCount(),
                    youtubeData.getCommentCount(),
                    youtubeData.getLikeCount(),
                    oddLengthComments
            );

            log.info("Sending {} odd-length comments to Telegram bot", oddLengthComments.size());
            youTubeDataBot.sendYoutubeData(filteredData);
        } else {
            log.warn("No odd-length comments found for video: {} (out of {} total comments)",
                    youtubeData.getVideoTitle(), youtubeData.getComments().size());
        }
    }
}