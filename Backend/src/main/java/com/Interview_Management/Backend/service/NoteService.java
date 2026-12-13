package com.Interview_Management.Backend.service;

import com.Interview_Management.Backend.common.exception.ResourceNotFoundException;
import com.Interview_Management.Backend.job.Job;
import com.Interview_Management.Backend.job.JobRepository;
import com.Interview_Management.Backend.note.Note;
import com.Interview_Management.Backend.note.NoteRepository;
import com.Interview_Management.Backend.note.dto.NoteRequest;
import com.Interview_Management.Backend.note.dto.NoteResponse;
import com.Interview_Management.Backend.security.CurrentUser;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteService {
    private final NoteRepository noteRepository;
    private final JobRepository jobRepository;

    private final CurrentUser currentUser;

    public NoteService(NoteRepository noteRepository, JobRepository jobRepository, CurrentUser currentUser) {
        this.currentUser = currentUser;
        this.noteRepository = noteRepository;
        this.jobRepository = jobRepository;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> listAll() {
        return noteRepository.findAllByJob_Company_OwnerIdOrderByUpdatedAtDesc(currentUser.id()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> listForJob(Integer jobId) {
        requireJob(jobId);
        return noteRepository.findAllByJob_IdAndJob_Company_OwnerIdOrderByUpdatedAtDesc(jobId, currentUser.id()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public NoteResponse get(UUID id) {
        return toResponse(findNote(id));
    }

    @Transactional
    public NoteResponse create(Integer jobId, NoteRequest request) {
        Note note = new Note();
        note.setJob(requireJob(jobId));
        note.setNote(request.note().trim());
        return toResponse(noteRepository.save(note));
    }

    @Transactional
    public NoteResponse update(UUID id, NoteRequest request) {
        Note note = findNote(id);
        note.setNote(request.note().trim());
        return toResponse(noteRepository.save(note));
    }

    @Transactional
    public void delete(UUID id) {
        noteRepository.delete(findNote(id));
    }

    private Job requireJob(Integer jobId) {
        return jobRepository.findByIdAndCompany_OwnerId(jobId, currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Job not found: " + jobId));
    }

    private Note findNote(UUID id) {
        return noteRepository.findByIdAndJob_Company_OwnerId(id, currentUser.id())
                .orElseThrow(() -> new ResourceNotFoundException("Note not found: " + id));
    }

    private NoteResponse toResponse(Note note) {
        Job job = note.getJob();
        return new NoteResponse(note.getId(), job.getId(), job.getJobTitle(),
                job.getCompany().getId(), job.getCompany().getCompanyName(), note.getNote(),
                note.getCreatedAt(), note.getUpdatedAt());
    }
}
