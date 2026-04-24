package com.wolf.jde.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final StringRedisTemplate redisTemplate;

    public void handleBotNotification(Long userId, String message) {

        String cooldownKey = "user:" + userId + ":notif_cooldown";
        String pendingListKey = "user:" + userId + ":pending_notifs";

        Boolean exists = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(exists)) {
            redisTemplate.opsForList().rightPush(
                    pendingListKey,
                    message
            );

            System.out.println("Notification batched in Redis.");
            return;
        }

        System.out.println("Push Notification Sent to User");

        redisTemplate.opsForValue().set(
                cooldownKey,
                "blocked",
                15,
                TimeUnit.MINUTES
        );
    }
}