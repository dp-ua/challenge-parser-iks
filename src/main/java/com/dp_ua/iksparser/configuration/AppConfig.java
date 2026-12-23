package com.dp_ua.iksparser.configuration;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.core.task.TaskExecutor;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import com.dp_ua.iksparser.bot.Bot;
import com.dp_ua.iksparser.bot.abilities.response.ResponseContentGenerator;
import com.dp_ua.iksparser.bot.abilities.response.ResponseType;
import com.dp_ua.iksparser.bot.abilities.response.ResponseTypeMarker;

import jakarta.persistence.EntityManagerFactory;
import lombok.extern.slf4j.Slf4j;

@Configuration
@Slf4j
@EnableAsync
@EnableScheduling
public class AppConfig {

    @Bean
    public Bot bot(TelegramBotProperties properties, ApplicationEventPublisher publisher) {
        var name = properties.getName();
        log.info("Bot name:[{}] Bot token:[{}...]", name, properties.getToken().substring(0, 10));
        return new Bot(name, publisher);
    }

    @Bean
    public TelegramClient telegramClient(TelegramBotProperties properties) {
        return new OkHttpTelegramClient(properties.getToken());
    }

    @Bean
    public PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
        var transactionManager = new JpaTransactionManager();
        transactionManager.setEntityManagerFactory(entityManagerFactory);
        return transactionManager;
    }

    @Bean("taskExecutor")
    public TaskExecutor defaultTaskExecutor() {
        var executor = new SimpleAsyncTaskExecutor();
        executor.setThreadNamePrefix("DefaultExecutor-");
        return executor;
    }

    /**
     * Competition updates run strictly one at a time (participants and coaches are shared between
     * competitions, parallel updates created duplicates). Extra requests wait in the queue.
     */
    @Bean("updateExecutor")
    public ExecutorService updateExecutor() {
        return Executors.newSingleThreadExecutor(new CustomizableThreadFactory("UpdateExecutor-"));
    }

    /** Owns the long polling sessions; closed (sessions stopped) together with the context. */
    @Bean(destroyMethod = "close")
    public TelegramBotsLongPollingApplication telegramBotsApplication() {
        return new TelegramBotsLongPollingApplication();
    }

    @Bean
    public Map<ResponseType, Class<? extends ResponseContentGenerator>> contentMap(List<ResponseContentGenerator> contentGenerators) {
        var contentMap = contentGenerators.stream()
                .filter(content -> content.getClass().isAnnotationPresent(ResponseTypeMarker.class))
                .collect(Collectors.toMap(
                        content -> content.getClass().getAnnotation(ResponseTypeMarker.class).value(),
                        ResponseContentGenerator::getClass,
                        (existing, replacement) -> {
                            log.warn("Duplicate ResponseType: {}. Using the existing implementation: {}",
                                    existing.getSimpleName(), replacement.getSimpleName());
                            return existing;
                        }
                ));
        contentMap.forEach((key, value) -> log.info("key: [{}], class: {}", key, value.getSimpleName()));
        return contentMap;
    }

}
