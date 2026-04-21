package com.wolf.jde.service;

import com.wolf.jde.entity.Comment;
import com.wolf.jde.repository.CommentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final StringRedisTemplate redisTemplate;

    public String addReply(Long userId, Long postId, String content, Integer depthLevel) {
        if (depthLevel > 20) {
            return "Reply rejected: Maximum comment depth reached.";
        }

        String cooldownKey = "reply_limit:user:" + userId;

        Boolean exists = redisTemplate.hasKey(cooldownKey);

        if (Boolean.TRUE.equals(exists)) {
            return "Reply rejected: You can only reply once every 15 minutes.";
        }

        redisTemplate.opsForValue().set(
                cooldownKey,
                "blocked",
                15,
                TimeUnit.MINUTES
        );

        Comment comment = Comment.builder()
                .authorId(userId)
                .postId(postId)
                .content(content)
                .depthLevel(depthLevel)
                .createdAt(LocalDateTime.now())
                .build();

        commentRepository.save(comment);

        return "Reply added successfully.";
    }
}