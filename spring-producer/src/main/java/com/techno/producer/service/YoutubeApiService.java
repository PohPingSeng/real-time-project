package com.techno.producer.service;

import com.google.api.services.youtube.YouTube;
import com.google.api.services.youtube.model.Channel;
import com.google.api.services.youtube.model.ChannelListResponse;
import com.google.api.services.youtube.model.CommentThread;
import com.google.api.services.youtube.model.CommentThreadListResponse;
import com.google.api.services.youtube.model.Video;
import com.google.api.services.youtube.model.VideoListResponse;
import com.techno.producer.model.CommentData;
import com.techno.producer.model.VideoData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class YoutubeApiService {

    private static final Logger log = LoggerFactory.getLogger(YoutubeApiService.class);

    private final YouTube youtubeService;
    private static final int MAX_COMMENTS_TO_FETCH = 15;

    @Value("${youtube.api.key:AIzaSyDmipFDRrzkFztQBqUHWTenvNpT9Poo3tk}")
    private String apiKey;

    @Autowired
    public YoutubeApiService(YouTube youtubeService) {
        this.youtubeService = youtubeService;
    }

    public VideoData fetchVideoData(String videoUrl) {
        try {
            String videoId = extractVideoId(videoUrl);
            
            // Fetch video details
            VideoListResponse videoResponse = youtubeService.videos()
                    .list(Arrays.asList("snippet", "statistics"))
                    .setId(Arrays.asList(videoId))
                    .setKey(apiKey)
                    .execute();

            if (videoResponse.getItems().isEmpty()) {
                log.error("No video found with ID: {}", videoId);
                return null;
            }

            Video video = videoResponse.getItems().get(0);
            String channelId = video.getSnippet().getChannelId();
            
            // Fetch channel details
            ChannelListResponse channelResponse = youtubeService.channels()
                    .list(Arrays.asList("snippet", "statistics"))
                    .setId(Arrays.asList(channelId))
                    .setKey(apiKey)
                    .execute();

            if (channelResponse.getItems().isEmpty()) {
                log.error("No channel found with ID: {}", channelId);
                return null;
            }

            Channel channel = channelResponse.getItems().get(0);
            
            // Build VideoData object
            VideoData videoData = new VideoData(
                    videoId,
                    videoUrl,
                    channel.getSnippet().getTitle(),
                    bigIntegerToLong(channel.getStatistics().getSubscriberCount()),
                    bigIntegerToLong(channel.getStatistics().getVideoCount()),
                    bigIntegerToLong(video.getStatistics().getCommentCount()),
                    bigIntegerToLong(video.getStatistics().getLikeCount()),
                    video.getSnippet().getTitle()
            );
            
            // Fetch and add comments
            fetchCommentsForVideo(videoData);
            
            return videoData;
        } catch (IOException e) {
            log.error("Error fetching data from YouTube API", e);
            return null;
        }
    }

    private void fetchCommentsForVideo(VideoData videoData) {
        try {
            CommentThreadListResponse response = youtubeService.commentThreads()
                    .list(Arrays.asList("snippet"))
                    .setVideoId(videoData.getVideoId())
                    .setKey(apiKey)
                    .setMaxResults((long) MAX_COMMENTS_TO_FETCH)
                    .execute();

            for (CommentThread commentThread : response.getItems()) {
                String commentText = commentThread.getSnippet().getTopLevelComment().getSnippet().getTextDisplay();

                // Add the text to the video's comments list
                videoData.addComment(commentText);
            }
            
        } catch (IOException e) {
            log.error("Error fetching comments from YouTube API for video {}: {}", 
                      videoData.getVideoId(), e.getMessage());
        }
    }

    public List<CommentData> fetchVideoComments(VideoData videoData) {
        List<CommentData> comments = new ArrayList<>();
        try {
            CommentThreadListResponse response = youtubeService.commentThreads()
                    .list(Arrays.asList("snippet"))
                    .setVideoId(videoData.getVideoId())
                    .setKey(apiKey)
                    .setMaxResults(100L)
                    .execute();

            for (CommentThread commentThread : response.getItems()) {
                CommentData commentData = new CommentData(
                        commentThread.getId(),
                        videoData.getVideoId(),
                        commentThread.getSnippet().getTopLevelComment().getSnippet().getTextDisplay(),
                        commentThread.getSnippet().getTopLevelComment().getSnippet().getAuthorDisplayName(),
                        commentThread.getSnippet().getTopLevelComment().getSnippet().getPublishedAt().toString(),
                        videoData
                );
                comments.add(commentData);
            }
            return comments;
        } catch (IOException e) {
            log.error("Error fetching comments from YouTube API", e);
            return comments;
        }
    }

    private String extractVideoId(String videoUrl) {
        if (videoUrl.contains("v=")) {
            return videoUrl.split("v=")[1].split("&")[0];
        } else if (videoUrl.contains("youtu.be/")) {
            return videoUrl.split("youtu.be/")[1];
        }
        return videoUrl; // Assume the input is already a video ID
    }

    private Long bigIntegerToLong(BigInteger bigInteger) {
        return bigInteger != null ? bigInteger.longValue() : 0L;
    }
}