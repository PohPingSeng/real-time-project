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
public class CommentData implements Serializable {
    
    private String commentId;
    private String videoId;
    private String commentText;
    private String authorName;
    private String publishedAt;
    private VideoData videoData;
    
    public boolean isCommentLengthOdd() {
        return commentText != null && commentText.length() % 2 != 0;
    }
}
