package com.techno.consumer.model;

import java.io.Serializable;

public class CommentData implements Serializable {

    private String commentId;
    private String videoId;
    private String commentText;
    private String authorName;
    private String publishedAt;
    private VideoData videoData;

    public CommentData() {}

    public CommentData(String commentId, String videoId, String commentText, String authorName,
                      String publishedAt, VideoData videoData) {
        this.commentId = commentId;
        this.videoId = videoId;
        this.commentText = commentText;
        this.authorName = authorName;
        this.publishedAt = publishedAt;
        this.videoData = videoData;
    }

    public String getCommentId() {
        return commentId;
    }

    public void setCommentId(String commentId) {
        this.commentId = commentId;
    }

    public String getVideoId() {
        return videoId;
    }

    public void setVideoId(String videoId) {
        this.videoId = videoId;
    }

    public String getCommentText() {
        return commentText;
    }

    public void setCommentText(String commentText) {
        this.commentText = commentText;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(String publishedAt) {
        this.publishedAt = publishedAt;
    }

    public VideoData getVideoData() {
        return videoData;
    }

    public void setVideoData(VideoData videoData) {
        this.videoData = videoData;
    }

    public boolean isCommentLengthOdd() {
        return commentText != null && commentText.length() % 2 != 0;
    }
}