package com.techno.consumer.model;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AnalyticsData {

    private YoutubeData highestSubscribers;
    private YoutubeData highestVideos;
    private YoutubeData highestComments;
    private YoutubeData highestLikes;

    // Additional feature 1: Most active channels (channels with most videos)
    private Map<String, Integer> mostActiveChannels = new ConcurrentHashMap<>();

    // Additional feature 2: Average statistics
    private double averageSubscribers;
    private double averageVideos;
    private double averageComments;
    private double averageLikes;

    private int totalVideosProcessed;

    public YoutubeData getHighestSubscribers() {
        return highestSubscribers;
    }

    public void setHighestSubscribers(YoutubeData highestSubscribers) {
        this.highestSubscribers = highestSubscribers;
    }

    public YoutubeData getHighestVideos() {
        return highestVideos;
    }

    public void setHighestVideos(YoutubeData highestVideos) {
        this.highestVideos = highestVideos;
    }

    public YoutubeData getHighestComments() {
        return highestComments;
    }

    public void setHighestComments(YoutubeData highestComments) {
        this.highestComments = highestComments;
    }

    public YoutubeData getHighestLikes() {
        return highestLikes;
    }

    public void setHighestLikes(YoutubeData highestLikes) {
        this.highestLikes = highestLikes;
    }

    public Map<String, Integer> getMostActiveChannels() {
        return mostActiveChannels;
    }

    public void setMostActiveChannels(Map<String, Integer> mostActiveChannels) {
        this.mostActiveChannels = mostActiveChannels;
    }

    public double getAverageSubscribers() {
        return averageSubscribers;
    }

    public void setAverageSubscribers(double averageSubscribers) {
        this.averageSubscribers = averageSubscribers;
    }

    public double getAverageVideos() {
        return averageVideos;
    }

    public void setAverageVideos(double averageVideos) {
        this.averageVideos = averageVideos;
    }

    public double getAverageComments() {
        return averageComments;
    }

    public void setAverageComments(double averageComments) {
        this.averageComments = averageComments;
    }

    public double getAverageLikes() {
        return averageLikes;
    }

    public void setAverageLikes(double averageLikes) {
        this.averageLikes = averageLikes;
    }

    public int getTotalVideosProcessed() {
        return totalVideosProcessed;
    }

    public void setTotalVideosProcessed(int totalVideosProcessed) {
        this.totalVideosProcessed = totalVideosProcessed;
    }
}