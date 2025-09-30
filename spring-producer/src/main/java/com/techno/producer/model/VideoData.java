package com.techno.producer.model;

import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "video_data")
public class VideoData implements Serializable {

    @Id
    private String videoId;
    private String videoUrl;
    private String channelName;
    private Long subscriberCount;
    private Long videoCount;
    private Long commentCount;
    private Long likeCount;
    private String videoTitle;
    private boolean processed = true;

    @Transient
    private List<String> comments;

    public VideoData() {
        this.comments = new ArrayList<>();
    }

    public VideoData(String videoId, String videoUrl, String channelName, Long subscriberCount,
                    Long videoCount, Long commentCount, Long likeCount, String videoTitle) {
        this.videoId = videoId;
        this.videoUrl = videoUrl;
        this.channelName = channelName;
        this.subscriberCount = subscriberCount;
        this.videoCount = videoCount;
        this.commentCount = commentCount;
        this.likeCount = likeCount;
        this.videoTitle = videoTitle;
        this.comments = new ArrayList<>();
        this.processed = true;
    }

    public String getVideoId() {
        return videoId;
    }

    public void setVideoId(String videoId) {
        this.videoId = videoId;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public void setVideoUrl(String videoUrl) {
        this.videoUrl = videoUrl;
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

    public String getVideoTitle() {
        return videoTitle;
    }

    public void setVideoTitle(String videoTitle) {
        this.videoTitle = videoTitle;
    }
    
    public boolean isProcessed() {
        return processed;
    }

    public boolean getProcessed() {
        return processed;
    }

    public void setProcessed(boolean processed) {
        this.processed = processed;
    }

    public List<String> getComments() {
        return comments != null ? comments : new ArrayList<>();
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
}