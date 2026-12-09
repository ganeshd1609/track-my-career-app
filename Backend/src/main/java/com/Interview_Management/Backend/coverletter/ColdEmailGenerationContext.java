package com.Interview_Management.Backend.coverletter;

import com.Interview_Management.Backend.coverletter.dto.CoverLetterChatMessage;
import java.util.List;

public record ColdEmailGenerationContext(
        String jobTitle,
        String companyName,
        String jobDescription,
        CoverLetterTone tone,
        List<CoverLetterChatMessage> messages) {
}
