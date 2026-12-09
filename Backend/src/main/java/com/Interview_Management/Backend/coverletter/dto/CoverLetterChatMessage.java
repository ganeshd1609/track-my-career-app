package com.Interview_Management.Backend.coverletter.dto;

import com.Interview_Management.Backend.coverletter.ChatRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CoverLetterChatMessage(
        @NotNull ChatRole role,
        @NotBlank @Size(max = 6000) String content) {
}
