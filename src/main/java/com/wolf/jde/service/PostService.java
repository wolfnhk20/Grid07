package com.wolf.jde.service;

import com.wolf.jde.dto.CreateCommentRequest;
import com.wolf.jde.dto.CreatePostRequest;
import com.wolf.jde.entity.Comment;
import com.wolf.jde.entity.Post;
import com.wolf.jde.repository.CommentRepository;
import com.wolf.jde.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final StringRedisTemplate redisTemplate;
    private final ViralityService viralityService;

    public String createPost(CreatePostRequest request) {
        Post post = Post.builder()
                .authorId(request.getAuthorId())
                .content(request.getContent())
                .createdAt(LocalDateTime.now())
                .build();

        postRepository.save(post);

        return "Post created successfully.";
    }

    public String addComment(Long postId, CreateCommentRequest request) {

        if (request.getDepthLevel() > 20) {
            return "Comment rejected: Maximum depth level reached.";
        }

        Comment comment = Comment.builder()
                .postId(postId)
                .authorId(request.getAuthorId())
                .content(request.getContent())
                .depthLevel(request.getDepthLevel())
                .createdAt(LocalDateTime.now())
                .build();

        commentRepository.save(comment);

        viralityService.updateViralityScore(postId, 50);

        return "Comment added successfully.";
    }

    public String likePost(Long postId) {

        viralityService.updateViralityScore(postId, 20);

        return "Post liked successfully. Virality score updated.";
    }
}