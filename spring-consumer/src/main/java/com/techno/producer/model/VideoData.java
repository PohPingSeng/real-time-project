package com.techno.producer.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VideoData implements Serializable {
    
    private String videoId;
    private String videoUrl;
    private String channelName;
    private Long subscriberCount;
    private Long videoCount;
    private Long commentCount;
    private Long likeCount;
    private String videoTitle;
}
