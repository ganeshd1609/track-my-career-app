package com.Interview_Management.Backend.note;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoteRepository extends JpaRepository<Note, UUID> {
    Optional<Note> findByIdAndJob_Company_OwnerId(UUID id, UUID ownerId);

    List<Note> findAllByJob_Company_OwnerIdOrderByUpdatedAtDesc(UUID ownerId);

    List<Note> findAllByJob_IdAndJob_Company_OwnerIdOrderByUpdatedAtDesc(Integer jobId, UUID ownerId);
}
