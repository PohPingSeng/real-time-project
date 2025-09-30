package com.techno.producer.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class YoutubeData implements Serializable {
    private String videoId;
    private String videoTitle;
    private String channelName;
    private Long subscriberCount;
    private Long videoCount;
    private Long commentCount;
    private Long likeCount;
    private List<String> comments;
    
    public YoutubeData() {
        this.comments = new ArrayList<>();
    }
    
    public YoutubeData(String videoId, String videoTitle, String channelName, Long subscriberCount,
                      Long videoCount, Long commentCount, Long likeCount, List<String> comments) {
        this.videoId = videoId;
        this.videoTitle = videoTitle;
        this.channelName = channelName;
        this.subscriberCount = subscriberCount;
        this.videoCount = videoCount;
        this.commentCount = commentCount;
        this.likeCount = likeCount;
        this.comments = comments != null ? comments : new ArrayList<>();
    }
    
    public String getVideoId() {
        return videoId;
    }
    
    public void setVideoId(String videoId) {
        this.videoId = videoId;
    }
    
    public String getVideoTitle() {
        return videoTitle;
    }
    
    public void setVideoTitle(String videoTitle) {
        this.videoTitle = videoTitle;
    }
    
    public String getChannelName() {
        return channelName;
    }
    
    public void setChannelName(String channelName) {
        this.channelName = channelName;
    }
    
    public Long getSubscriberCount() {
        return subscriberCount;
    }
    
    public void setSubscriberCount(Long subscriberCount) {
        this.subscriberCount = subscriberCount;
    }
    
    public Long getVideoCount() {
        return videoCount;
    }
    
    public void setVideoCount(Long videoCount) {
        this.videoCount = videoCount;
    }
    
    public Long getCommentCount() {
        return commentCount;
    }
    
    public void setCommentCount(Long commentCount) {
        this.commentCount = commentCount;
    }
    
    public Long getLikeCount() {
        return likeCount;
    }
    
    public void setLikeCount(Long likeCount) {
        this.likeCount = likeCount;
    }
    
    public List<String> getComments() {
        return comments;
    }
    
    public void setComments(List<String> comments) {
        this.comments = comments;
    }
    
    public void addComment(String comment) {
        if (this.comments == null) {
            this.comments = new ArrayList<>();
        }
        this.comments.add(comment);
    }
    
    // Backward compatibility method for existing code
    public String getCommentText() {
        if (comments != null && !comments.isEmpty()) {
            return comments.get(0);
        }
        return "";
    }
    
    public void setCommentText(String commentText) {
        if (this.comments == null) {
            this.comments = new ArrayList<>();
        }
        if (!this.comments.isEmpty()) {
            this.comments.set(0, commentText);
        } else {
            this.comments.add(commentText);
        }
    }
}
