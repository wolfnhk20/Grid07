package com.wolf.jde.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class BotReplyService {

    private final StringRedisTemplate redisTemplate;
    private final ViralityService viralityService;
    private final NotificationService notificationService;

    public String botReply(Long postId, Long botId, Long humanId, Integer depthLevel) {

        if (depthLevel > 20) {
            return "Rejected: Maximum depth level reached.";
        }

        String botCountKey = "post:" + postId + ":bot_count";

        Long currentCount = redisTemplate.opsForValue().increment(botCountKey);

        if (currentCount != null && currentCount > 100) {
            redisTemplate.opsForValue().decrement(botCountKey);
            return "Rejected: Bot reply limit reached (100 max).";
        }

        String cooldownKey =
                "cooldown:bot_" + botId + ":human_" + humanId;

        Boolean exists = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(exists)) {
            redisTemplate.opsForValue().decrement(botCountKey);
            return "Rejected: Cooldown active for this bot-human pair.";
        }

        // Set cooldown for 10 min
        redisTemplate.opsForValue().set(
                cooldownKey,
                "blocked",
                10,
                TimeUnit.MINUTES
        );

        viralityService.updateViralityScore(postId, 1);

        notificationService.handleBotNotification(
                humanId,
                "Bot " + botId + " replied to your post"
        );

        return "Bot reply allowed.";
    }
}