package com.techno.bot.service;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import java.util.ArrayList;

public class CommentFilterTest {

    @Test
    public void testOddLengthCommentFiltering() {
        // Test comments with different lengths
        List<String> allComments = Arrays.asList(
            "Hi",           // 2 chars - even
            "Hello",        // 5 chars - odd
            "Great video!", // 12 chars - even
            "Nice",         // 4 chars - even
            "Amazing",      // 7 chars - odd
            "Cool!",        // 5 chars - odd
            "Thanks",       // 6 chars - even
            "Wow"           // 3 chars - odd
        );
        
        // Filter for odd-length comments
        List<String> oddLengthComments = new ArrayList<>();
        for (String comment : allComments) {
            if (comment != null && comment.length() % 2 != 0) {
                oddLengthComments.add(comment);
            }
        }
        
        // Expected odd-length comments: "Hello" (5), "Amazing" (7), "Cool!" (5), "Wow" (3)
        assertEquals(4, oddLengthComments.size());
        assertTrue(oddLengthComments.contains("Hello"));
        assertTrue(oddLengthComments.contains("Amazing"));
        assertTrue(oddLengthComments.contains("Cool!"));
        assertTrue(oddLengthComments.contains("Wow"));
        
        // Should not contain even-length comments
        assertFalse(oddLengthComments.contains("Hi"));
        assertFalse(oddLengthComments.contains("Great video!"));
        assertFalse(oddLengthComments.contains("Nice"));
        assertFalse(oddLengthComments.contains("Thanks"));
        
        System.out.println("All comments: " + allComments);
        System.out.println("Odd-length comments: " + oddLengthComments);
        
        for (String comment : allComments) {
            System.out.println("'" + comment + "' - Length: " + comment.length() + " - " + 
                             (comment.length() % 2 == 0 ? "EVEN" : "ODD"));
        }
    }
}
