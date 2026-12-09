package com.Interview_Management.Backend.controller;

import com.Interview_Management.Backend.note.dto.NoteRequest;
import com.Interview_Management.Backend.note.dto.NoteResponse;
import com.Interview_Management.Backend.service.NoteService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1")
public class NoteController {
    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @GetMapping("/notes")
    public List<NoteResponse> listAll() {
        return noteService.listAll();
    }

    @GetMapping("/notes/{id}")
    public NoteResponse get(@PathVariable UUID id) {
        return noteService.get(id);
    }

    @GetMapping("/jobs/{jobId}/notes")
    public List<NoteResponse> listForJob(@PathVariable Integer jobId) {
        return noteService.listForJob(jobId);
    }

    @PostMapping("/jobs/{jobId}/notes")
    public ResponseEntity<NoteResponse> create(@PathVariable Integer jobId,
                                               @Valid @RequestBody NoteRequest request) {
        NoteResponse response = noteService.create(jobId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/notes/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/notes/{id}")
    public NoteResponse update(@PathVariable UUID id, @Valid @RequestBody NoteRequest request) {
        return noteService.update(id, request);
    }

    @DeleteMapping("/notes/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        noteService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
