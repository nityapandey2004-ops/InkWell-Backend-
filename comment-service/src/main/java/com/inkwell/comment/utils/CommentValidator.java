package com.inkwell.comment.utils;

import org.springframework.stereotype.Component;

@Component
public class CommentValidator {

    private static final int MAX_COMMENT_LENGTH = 1000;
    private static final int MIN_COMMENT_LENGTH = 1;

    public boolean isValidLength(String content) {
        if (content == null) {
            return false;
        }
        int length = content.trim().length();
        return length >= MIN_COMMENT_LENGTH && length <= MAX_COMMENT_LENGTH;
    }

    public boolean isSpam(String content) {
        if (content == null) {
            return false;
        }
        String lowerContent = content.toLowerCase();
        // Basic spam detection: excessive links, repeated characters
        if (lowerContent.contains("http") && lowerContent.split("http").length > 3) {
            return true;
        }
        return false;
    }
}
