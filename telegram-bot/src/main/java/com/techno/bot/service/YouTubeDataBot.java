package com.techno.bot.service;

import com.techno.bot.model.CommentData;
import com.techno.bot.model.YoutubeData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class YouTubeDataBot extends TelegramLongPollingBot {

    private static final Logger log = LoggerFactory.getLogger(YouTubeDataBot.class);

    @Value("${telegram.bot.username}")
    private String botUsername;

    @Value("${telegram.bot.token}")
    private String botToken;

    private final Set<String> subscribedChatIds = new HashSet<>();

    @Override
    public String getBotUsername() {
        return botUsername;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String messageText = update.getMessage().getText();
            String chatId = update.getMessage().getChatId().toString();

            if ("/start".equals(messageText)) {
                StringBuilder welcomeMsg = new StringBuilder();
                welcomeMsg.append("🎉 *WELCOME TO YOUTUBE ANALYTICS BOT* 🎉\n");
                welcomeMsg.append("═══════════════════════════════════════\n\n");
                welcomeMsg.append("🤖 *Bot Features:*\n");
                welcomeMsg.append("• 📊 Real-time YouTube analytics\n");
                welcomeMsg.append("• 💬 Odd-length comment detection\n");
                welcomeMsg.append("• 🔔 Instant notifications\n");
                welcomeMsg.append("• 📈 Channel statistics tracking\n\n");
                welcomeMsg.append("🎯 *You're now subscribed!*\n");
                welcomeMsg.append("You'll receive notifications when odd-length comments are detected.\n\n");
                welcomeMsg.append("📱 *Available Commands:*\n");
                welcomeMsg.append("• `/start` - Subscribe to notifications\n");
                welcomeMsg.append("• `/stop` - Unsubscribe from notifications\n\n");
                welcomeMsg.append("🚀 *Ready to analyze YouTube data!*");

                sendTextMessage(chatId, welcomeMsg.toString());

                if (!subscribedChatIds.contains(chatId)) {
                    subscribedChatIds.add(chatId);
                    log.info("New chat subscribed: {}", chatId);
                }
            } else if ("/stop".equals(messageText)) {
                subscribedChatIds.remove(chatId);
                StringBuilder stopMsg = new StringBuilder();
                stopMsg.append("👋 *UNSUBSCRIBED SUCCESSFULLY* 👋\n");
                stopMsg.append("═══════════════════════════════════\n\n");
                stopMsg.append("🔕 You will no longer receive notifications.\n");
                stopMsg.append("📱 Send `/start` anytime to resubscribe!\n\n");
                stopMsg.append("Thank you for using YouTube Analytics Bot! 🙏");

                sendTextMessage(chatId, stopMsg.toString());
                log.info("Chat unsubscribed: {}", chatId);
            } else {
                StringBuilder helpMsg = new StringBuilder();
                helpMsg.append("❓ *HELP & COMMANDS* ❓\n");
                helpMsg.append("═══════════════════════════\n\n");
                helpMsg.append("📱 *Available Commands:*\n");
                helpMsg.append("• `/start` - Subscribe to notifications\n");
                helpMsg.append("• `/stop` - Unsubscribe from notifications\n\n");
                helpMsg.append("🤖 *About This Bot:*\n");
                helpMsg.append("This bot analyzes YouTube videos and sends notifications when comments with odd character lengths are detected.\n\n");
                helpMsg.append("🔔 *Get Started:*\n");
                helpMsg.append("Send `/start` to begin receiving notifications!");

                sendTextMessage(chatId, helpMsg.toString());
            }
        }
    }

    public void sendCommentNotification(CommentData commentData) {
        if (commentData == null || !commentData.isCommentLengthOdd()) {
            return;
        }
        
        if (subscribedChatIds.isEmpty()) {
            log.info("No subscribers to send comment notification to.");
            return;
        }

        // Enhanced video information message
        StringBuilder videoInfoBuilder = new StringBuilder();
        videoInfoBuilder.append("🎬 *NEW YOUTUBE VIDEO ALERT* 🎬\n");
        videoInfoBuilder.append("═══════════════════════════\n\n");
        videoInfoBuilder.append("📺 *").append(commentData.getVideoData().getVideoTitle()).append("*\n\n");
        videoInfoBuilder.append("👤 *Channel:* ").append(commentData.getVideoData().getChannelName()).append("\n");
        videoInfoBuilder.append("👥 *Subscribers:* `").append(formatNumber(commentData.getVideoData().getSubscriberCount())).append("`\n");
        if (commentData.getVideoData().getVideoCount() != null) {
            videoInfoBuilder.append("🎥 *Total Videos:* `").append(formatNumber(commentData.getVideoData().getVideoCount())).append("`\n");
        }
        videoInfoBuilder.append("💬 *Comments:* `").append(formatNumber(commentData.getVideoData().getCommentCount())).append("`\n");
        videoInfoBuilder.append("👍 *Likes:* `").append(formatNumber(commentData.getVideoData().getLikeCount())).append("`\n\n");
        videoInfoBuilder.append("🔔 *Odd-Length Comment Detected!*\n\n");

        // Enhanced comment details message
        StringBuilder commentInfoBuilder = new StringBuilder();
        commentInfoBuilder.append("💭 *COMMENT ANALYSIS* 💭\n");
        commentInfoBuilder.append("═══════════════════════════\n\n");
        commentInfoBuilder.append("📝 *Comment Text:*\n");
        commentInfoBuilder.append("```\n").append(commentData.getCommentText()).append("\n```\n\n");
        commentInfoBuilder.append("✍️ *Author:* ").append(commentData.getAuthorName() != null ? commentData.getAuthorName() : "🔒 Anonymous").append("\n");
        commentInfoBuilder.append("📅 *Published:* ").append(commentData.getPublishedAt() != null ? formatDate(commentData.getPublishedAt()) : "⏰ Unknown").append("\n");
        commentInfoBuilder.append("📏 *Length:* `").append(commentData.getCommentText().length()).append("` characters\n");
        commentInfoBuilder.append("🎯 *Status:* ⚡ **ODD LENGTH** ⚡\n\n");
        commentInfoBuilder.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");

        String videoInfoMessage = videoInfoBuilder.toString();
        String commentInfoMessage = commentInfoBuilder.toString();

        for (String chatId : subscribedChatIds) {
            sendTextMessage(chatId, videoInfoMessage);
            sendTextMessage(chatId, commentInfoMessage);
        }
    }

    /**
     * Sends a batch notification for multiple comments from the same video
     */
    public void sendBatchCommentNotification(List<CommentData> comments) {
        if (comments == null || comments.isEmpty() || subscribedChatIds.isEmpty()) {
            return;
        }
        
        // Use the first comment's video data for video information
        CommentData firstComment = comments.get(0);
        
        // Enhanced batch video information
        StringBuilder videoInfoBuilder = new StringBuilder();
        videoInfoBuilder.append("🎯 *MULTIPLE ODD COMMENTS ALERT* 🎯\n");
        videoInfoBuilder.append("═══════════════════════════════════\n\n");
        videoInfoBuilder.append("📺 *").append(firstComment.getVideoData().getVideoTitle()).append("*\n\n");
        videoInfoBuilder.append("👤 *Channel:* ").append(firstComment.getVideoData().getChannelName()).append("\n");
        videoInfoBuilder.append("🔢 *Odd Comments Found:* `").append(comments.size()).append("`\n");
        videoInfoBuilder.append("📊 *Analysis Complete* ✅\n\n");

        String videoInfoMessage = videoInfoBuilder.toString();
        
        // Comment summaries
        StringBuilder commentsBuilder = new StringBuilder();
        commentsBuilder.append("💬 *Odd-Length Comments Summary:*\n\n");
        
        int count = 1;
        for (CommentData comment : comments) {
            // Truncate long comments in the summary
            String commentText = comment.getCommentText();
            if (commentText.length() > 50) {
                commentText = commentText.substring(0, 47) + "...";
            }
            
            commentsBuilder.append("*").append(count++).append(".* ");
            commentsBuilder.append(commentText).append(" (").append(comment.getCommentText().length()).append(" chars)\n");
            
            // If we're approaching Telegram's message limit, send this batch and start a new one
            if (commentsBuilder.length() > 3500 && count <= comments.size()) {
                commentsBuilder.append("\n*Continued in next message...*");
                String batchMessage = commentsBuilder.toString();
                
                for (String chatId : subscribedChatIds) {
                    sendTextMessage(chatId, batchMessage);
                }
                
                // Reset for next batch
                commentsBuilder = new StringBuilder();
                commentsBuilder.append("💬 *Continued: Odd-Length Comments*\n\n");
            }
        }
        
        // Send the video info message to all subscribers
        for (String chatId : subscribedChatIds) {
            sendTextMessage(chatId, videoInfoMessage);
        }
        
        // Send the comments summary if it's not empty
        if (commentsBuilder.length() > 0) {
            String commentsMessage = commentsBuilder.toString();
            for (String chatId : subscribedChatIds) {
                sendTextMessage(chatId, commentsMessage);
            }
        }
    }

    public void sendYoutubeData(YoutubeData youtubeData) {
        log.info("=== TELEGRAM BOT SEND YOUTUBE DATA ===");
        log.info("Received YoutubeData: {}", youtubeData != null ? youtubeData.getVideoTitle() : "NULL");

        if (youtubeData == null) {
            log.error("YoutubeData is null!");
            return;
        }

        if (youtubeData.getComments() == null || youtubeData.getComments().isEmpty()) {
            log.warn("YoutubeData has no comments for video: {}", youtubeData.getVideoTitle());
            return;
        }

        log.info("Number of subscribers: {}", subscribedChatIds.size());
        log.info("Subscriber chat IDs: {}", subscribedChatIds);

        if (subscribedChatIds.isEmpty()) {
            log.warn("No subscribers to send YouTube data notification to.");
            return;
        }

        log.info("Sending notification for {} odd-length comments", youtubeData.getComments().size());

        // Enhanced main video information
        StringBuilder videoInfoBuilder = new StringBuilder();
        videoInfoBuilder.append("🚀 *YOUTUBE ANALYTICS UPDATE* 🚀\n");
        videoInfoBuilder.append("═══════════════════════════════════\n\n");
        videoInfoBuilder.append("📺 *").append(youtubeData.getVideoTitle()).append("*\n\n");
        videoInfoBuilder.append("👤 *Channel:* ").append(youtubeData.getChannelName()).append("\n");
        videoInfoBuilder.append("👥 *Subscribers:* `").append(formatNumber(youtubeData.getSubscriberCount())).append("`\n");
        if (youtubeData.getVideoCount() != null) {
            videoInfoBuilder.append("🎥 *Channel Videos:* `").append(formatNumber(youtubeData.getVideoCount())).append("`\n");
        }
        videoInfoBuilder.append("💬 *Total Comments:* `").append(formatNumber(youtubeData.getCommentCount())).append("`\n");
        videoInfoBuilder.append("👍 *Likes:* `").append(formatNumber(youtubeData.getLikeCount())).append("`\n");
        videoInfoBuilder.append("🎯 *Odd Comments:* `").append(youtubeData.getComments().size()).append("`\n\n");
        videoInfoBuilder.append("🔍 *Detailed Analysis Below* ⬇️\n\n");

        // Enhanced comments details
        StringBuilder commentsBuilder = new StringBuilder();
        commentsBuilder.append("💭 *ODD-LENGTH COMMENTS ANALYSIS* 💭\n");
        commentsBuilder.append("═══════════════════════════════════\n\n");

        int count = 1;
        for (String comment : youtubeData.getComments()) {
            // Truncate long comments for display
            String displayComment = comment;
            if (comment.length() > 80) {
                displayComment = comment.substring(0, 77) + "...";
            }

            commentsBuilder.append("📝 *Comment #").append(count++).append("*\n");
            commentsBuilder.append("```\n").append(displayComment).append("\n```\n");
            commentsBuilder.append("📏 Length: `").append(comment.length()).append("` chars ⚡\n");
            commentsBuilder.append("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n\n");

            // If we're approaching Telegram's message limit, send this batch and start a new one
            if (commentsBuilder.length() > 3500 && count <= youtubeData.getComments().size()) {
                commentsBuilder.append("*Continued in next message...*");
                String batchMessage = commentsBuilder.toString();

                for (String chatId : subscribedChatIds) {
                    sendTextMessage(chatId, batchMessage);
                }

                // Reset for next batch
                commentsBuilder = new StringBuilder();
                commentsBuilder.append("💬 *Continued: Odd-Length Comments*\n\n");
            }
        }

        String videoInfoMessage = videoInfoBuilder.toString();

        // Send the video info message to all subscribers
        for (String chatId : subscribedChatIds) {
            sendTextMessage(chatId, videoInfoMessage);
        }

        // Send the comments if any
        if (commentsBuilder.length() > 0) {
            String commentsMessage = commentsBuilder.toString();
            for (String chatId : subscribedChatIds) {
                sendTextMessage(chatId, commentsMessage);
            }
        }
    }

    private void sendTextMessage(String chatId, String text) {
        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(chatId);
        sendMessage.setText(text);
        sendMessage.enableMarkdown(true);

        try {
            execute(sendMessage);
        } catch (TelegramApiException e) {
            log.error("Error sending message to Telegram chat {}: {}", chatId, e.getMessage());
            // Remove problematic chat IDs from the subscription list
            if (e.getMessage().contains("chat not found") ||
                e.getMessage().contains("bot was blocked") ||
                e.getMessage().contains("user is deactivated")) {
                subscribedChatIds.remove(chatId);
                log.info("Removed problematic chat ID from subscription list: {}", chatId);
            }
        }
    }

    /**
     * Format numbers with thousand separators for better readability
     */
    private String formatNumber(Long number) {
        if (number == null) return "0";
        return String.format("%,d", number);
    }

    /**
     * Format date string for better display
     */
    private String formatDate(String dateString) {
        if (dateString == null || dateString.trim().isEmpty()) {
            return "⏰ Unknown";
        }
        // Simple formatting - you can enhance this with proper date parsing if needed
        return dateString.length() > 10 ? dateString.substring(0, 10) : dateString;
    }
}