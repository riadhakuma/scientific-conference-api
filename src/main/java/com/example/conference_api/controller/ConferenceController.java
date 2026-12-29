package com.example.conference_api.controller;

import com.example.conference_api.dto.conference.ConferenceRequest;
import com.example.conference_api.dto.conference.ConferenceResponse;
import com.example.conference_api.dto.conference.ConferenceStateRequest;
import com.example.conference_api.enums.ConferenceStatus;
import com.example.conference_api.service.ConferenceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/conferences")
public class ConferenceController {

    private final ConferenceService conferenceService;

    public ConferenceController(ConferenceService conferenceService) {
        this.conferenceService = conferenceService;
    }

    @PostMapping
    public ResponseEntity<ConferenceResponse> createConference(@Valid @RequestBody ConferenceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(conferenceService.createConference(request));
    }

    @GetMapping
    public ResponseEntity<List<ConferenceResponse>> getConferences(
            @RequestParam(required = false) ConferenceStatus status,
            @RequestParam(required = false) String theme
    ) {
        return ResponseEntity.ok(conferenceService.getConferences(status, theme));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConferenceResponse> getConferenceById(@PathVariable UUID id) {
        return ResponseEntity.ok(conferenceService.getConferenceById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ConferenceResponse> updateConference(
            @PathVariable UUID id,
            @Valid @RequestBody ConferenceRequest request
    ) {
        return ResponseEntity.ok(conferenceService.updateConference(id, request));
    }

    @PatchMapping("/{id}/state")
    public ResponseEntity<ConferenceResponse> changeConferenceState(
            @PathVariable UUID id,
            @Valid @RequestBody ConferenceStateRequest request
    ) {
        return ResponseEntity.ok(conferenceService.changeConferenceState(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteConference(@PathVariable UUID id) {
        conferenceService.deleteConference(id);
        return ResponseEntity.noContent().build();
    }
}
