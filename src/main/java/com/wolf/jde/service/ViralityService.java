package com.wolf.jde.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ViralityService {

    private final StringRedisTemplate redisTemplate;

    public void updateViralityScore(Long postId, int points) {
        String key = "post:" + postId + ":virality_score";

        redisTemplate.opsForValue().increment(key, points);
    }

    public String getViralityScore(Long postId) {
        String key = "post:" + postId + ":virality_score";

        String score = redisTemplate.opsForValue().get(key);

        return score != null ? score : "0";
    }
}