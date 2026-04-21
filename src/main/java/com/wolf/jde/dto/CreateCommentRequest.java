package com.wolf.jde.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateCommentRequest {

    @NotNull(message = "Author ID is required")
    private Long authorId;

    @NotBlank(message = "Content cannot be empty")
    private String content;

    @NotNull(message = "Depth level is required")
    private Integer depthLevel;
}