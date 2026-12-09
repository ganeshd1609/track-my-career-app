package com.Interview_Management.Backend.coverletter;

import com.Interview_Management.Backend.coverletter.dto.ColdEmailDraft;

public interface AiCoverLetterService {
    ColdEmailDraft generate(ColdEmailGenerationContext context);
}
