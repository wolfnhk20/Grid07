package com.wolf.jde.controller;

import com.wolf.jde.service.BotReplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/bot")
@RequiredArgsConstructor
public class BotReplyController {

    private final BotReplyService botReplyService;

    @PostMapping("/reply")
    public String botReply(
            @RequestParam Long postId,
            @RequestParam Long botId,
            @RequestParam Long humanId,
            @RequestParam Integer depthLevel
    ) {
        return botReplyService.botReply(
                postId,
                botId,
                humanId,
                depthLevel
        );
    }
}