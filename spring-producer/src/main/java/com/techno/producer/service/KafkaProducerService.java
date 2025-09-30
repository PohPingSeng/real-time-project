package com.techno.producer.service;

import com.techno.producer.model.YoutubeData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducerService {

    private static final Logger log = LoggerFactory.getLogger(KafkaProducerService.class);

    private final KafkaTemplate<String, YoutubeData> kafkaTemplate;
    private final KafkaTemplate<String, String> stringKafkaTemplate;

    @Value("${app.kafka.topic.youtube-data}")
    private String topicName;

    @Value("${app.kafka.topic.youtube-deletion}")
    private String deletionTopicName;

    @Autowired
    public KafkaProducerService(KafkaTemplate<String, YoutubeData> kafkaTemplate,
                               KafkaTemplate<String, String> stringKafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
        this.stringKafkaTemplate = stringKafkaTemplate;
    }

    public void sendYoutubeData(YoutubeData youtubeData) {
        log.info("=== PRODUCER SENDING YOUTUBE DATA ===");
        log.info("Sending YouTube data to Kafka for video: {}", youtubeData.getVideoTitle());
        log.info("Topic: {}", topicName);
        log.info("Video ID: {}", youtubeData.getVideoId());
        log.info("Total comments: {}", youtubeData.getComments() != null ? youtubeData.getComments().size() : 0);

        if (youtubeData.getComments() != null) {
            for (int i = 0; i < youtubeData.getComments().size(); i++) {
                String comment = youtubeData.getComments().get(i);
                log.info("Comment {}: '{}' - Length: {} - {}",
                        i + 1,
                        comment,
                        comment.length(),
                        comment.length() % 2 == 0 ? "EVEN" : "ODD");
            }
        }

        kafkaTemplate.send(topicName, youtubeData.getVideoId(), youtubeData);
        log.info("Successfully sent YouTube data to Kafka");
    }

    public void sendVideoDeletionEvent(String videoId) {
        log.info("Sending deletion event for video ID: {}", videoId);
        stringKafkaTemplate.send(deletionTopicName, videoId, videoId);
    }
}