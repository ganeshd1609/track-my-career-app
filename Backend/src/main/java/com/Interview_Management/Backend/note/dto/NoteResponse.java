package com.Interview_Management.Backend.note.dto;

import java.time.Instant;
import java.util.UUID;

public record NoteResponse(
        UUID id,
        Integer jobId,
        String jobTitle,
        Integer companyId,
        String companyName,
        String note,
        Instant createdAt,
        Instant updatedAt) {
}
