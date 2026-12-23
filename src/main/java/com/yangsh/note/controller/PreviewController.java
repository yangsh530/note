package com.yangsh.note.controller;

import com.yangsh.note.service.MarkdownRenderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class PreviewController {

    private final MarkdownRenderService markdownRenderService;

    @PostMapping(value = "/api/preview",
            consumes = MediaType.TEXT_PLAIN_VALUE,
            produces = "text/html;charset=UTF-8")
    public String preview(@RequestBody(required = false) String markdown) {
        return markdownRenderService.render(markdown);
    }
}
