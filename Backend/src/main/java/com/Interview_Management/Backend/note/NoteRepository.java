package com.Interview_Management.Backend.note;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoteRepository extends JpaRepository<Note, UUID> {
    List<Note> findAllByOrderByUpdatedAtDesc();

    List<Note> findAllByJob_IdOrderByUpdatedAtDesc(Integer jobId);
}
