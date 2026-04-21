package com.wolf.jde.controller;

import com.wolf.jde.dto.CreateCommentRequest;
import com.wolf.jde.dto.CreatePostRequest;
import com.wolf.jde.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @PostMapping
    public String createPost(
            @Valid @RequestBody CreatePostRequest request
    ) {
        return postService.createPost(request);
    }

    @PostMapping("/{postId}/comments")
    public String addComment(
            @PathVariable Long postId,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        return postService.addComment(postId, request);
    }

    @PostMapping("/{postId}/like")
    public String likePost(
            @PathVariable Long postId
    ) {
        return postService.likePost(postId);
    }
}