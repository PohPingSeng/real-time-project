package com.techno.producer.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HtmlUtils {
    
    private static final Logger log = LoggerFactory.getLogger(HtmlUtils.class);
    
    /**
     * Strips HTML tags from a string
     * @param html The HTML string to strip
     * @return Plain text without HTML tags
     */
    public static String stripHtmlTags(String html) {
        if (html == null || html.isEmpty()) {
            return html;
        }
        
        try {
            // Remove HTML tags
            String text = html.replaceAll("<[^>]*>", "");
            
            // Replace common HTML entities
            text = text.replace("&amp;", "&")
                       .replace("&lt;", "<")
                       .replace("&gt;", ">")
                       .replace("&quot;", "\"")
                       .replace("&#39;", "'")
                       .replace("&nbsp;", " ");
            
            return text;
        } catch (Exception e) {
            log.error("Error stripping HTML tags from text: {}", e.getMessage());
            return html; // Return original text if there's an error
        }
    }
} 