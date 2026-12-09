package com.Interview_Management.Backend.coverletter.dto;

import com.Interview_Management.Backend.coverletter.CoverLetterTone;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ColdEmailChatRequest(
        @NotNull @Positive Integer jobId,
        @NotNull CoverLetterTone tone,
        @NotEmpty @Size(max = 15) List<@NotNull @Valid CoverLetterChatMessage> messages) {
}
