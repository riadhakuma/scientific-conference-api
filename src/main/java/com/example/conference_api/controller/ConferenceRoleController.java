package com.example.conference_api.controller;

import com.example.conference_api.dto.conference.RoleAssignmentRequest;
import com.example.conference_api.dto.conference.RoleResponse;
import com.example.conference_api.service.ConferenceRoleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class ConferenceRoleController {

    private final ConferenceRoleService conferenceRoleService;

    public ConferenceRoleController(ConferenceRoleService conferenceRoleService) {
        this.conferenceRoleService = conferenceRoleService;
    }

    @PostMapping("/api/conferences/{id}/roles")
    public ResponseEntity<RoleResponse> assignRole(
            @PathVariable UUID id,
            @Valid @RequestBody RoleAssignmentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(conferenceRoleService.assignRole(id, request));
    }

    @GetMapping("/api/conferences/{id}/roles")
    public ResponseEntity<List<RoleResponse>> getRolesByConference(@PathVariable UUID id) {
        return ResponseEntity.ok(conferenceRoleService.getRolesByConference(id));
    }

    @DeleteMapping("/api/conferences/{id}/roles/{roleId}")
    public ResponseEntity<Void> revokeRole(@PathVariable UUID id, @PathVariable UUID roleId) {
        conferenceRoleService.revokeRole(id, roleId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/users/{userId}/roles")
    public ResponseEntity<List<RoleResponse>> getRolesByUser(@PathVariable UUID userId) {
        return ResponseEntity.ok(conferenceRoleService.getRolesByUser(userId));
    }
}
