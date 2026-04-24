package com.wolf.jde.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
@RequiredArgsConstructor
public class NotificationScheduler {

    private final StringRedisTemplate redisTemplate;

    @Scheduled(fixedRate = 300000)
    public void processPendingNotifications() {

        Set<String> keys = redisTemplate.keys("user:*:pending_notifs");

        if (keys == null || keys.isEmpty()) {
            return;
        }

        for (String key : keys) {

            Long count = redisTemplate.opsForList().size(key);

            if (count != null && count > 0) {
                System.out.println(
                        "Summarized Push Notification: " +
                                "Bot X and " + count +
                                " others interacted with your posts."
                );

                // Clear list after summary
                redisTemplate.delete(key);
            }
        }
    }
}