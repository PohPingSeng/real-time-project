package com.techno.bot.config;

import com.techno.bot.service.YouTubeDataBot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Configuration
public class TelegramBotConfig {

    private final YouTubeDataBot youTubeDataBot;

    @Autowired
    public TelegramBotConfig(YouTubeDataBot youTubeDataBot) {
        this.youTubeDataBot = youTubeDataBot;
    }

    @Bean
    public TelegramBotsApi telegramBotsApi() throws TelegramApiException {
        TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
        api.registerBot(youTubeDataBot);
        return api;
    }
} 