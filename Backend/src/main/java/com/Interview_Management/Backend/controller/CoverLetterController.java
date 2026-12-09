package com.Interview_Management.Backend.controller;

import com.Interview_Management.Backend.coverletter.dto.ColdEmailChatRequest;
import com.Interview_Management.Backend.coverletter.dto.ColdEmailDraft;
import com.Interview_Management.Backend.service.CoverLetterChatService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cover-letters")
public class CoverLetterController {
    private final CoverLetterChatService coverLetterChatService;

    public CoverLetterController(CoverLetterChatService coverLetterChatService) {
        this.coverLetterChatService = coverLetterChatService;
    }

    @PostMapping("/generate")
    public ColdEmailDraft generate(@Valid @RequestBody ColdEmailChatRequest request) {
        return coverLetterChatService.generate(request);
    }
}
