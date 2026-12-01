package com.coderaah.medtrack.pharmacy.controller;

import com.coderaah.medtrack.pharmacy.dto.CancelSubmissionRequest;
import com.coderaah.medtrack.pharmacy.dto.PrescriptionSubmissionResponse;
import com.coderaah.medtrack.pharmacy.dto.RejectSubmissionRequest;
import com.coderaah.medtrack.pharmacy.dto.SubmitPrescriptionRequest;
import com.coderaah.medtrack.pharmacy.service.PrescriptionSubmissionService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PrescriptionSubmissionController {

    private final PrescriptionSubmissionService submissionService;

    public PrescriptionSubmissionController(PrescriptionSubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping("/prescriptions/{prescriptionId}/submissions")
    public ResponseEntity<PrescriptionSubmissionResponse> submit(
            @PathVariable Long prescriptionId,
            @Valid @RequestBody SubmitPrescriptionRequest request,
            @RequestParam Long actorUserId) {

        PrescriptionSubmissionResponse response =
                submissionService.submit(prescriptionId, request, actorUserId);

        return ResponseEntity
                .created(URI.create("/api/prescription-submissions/" + response.getId()))
                .body(response);
    }

    @GetMapping("/prescription-submissions/{id}")
    public ResponseEntity<PrescriptionSubmissionResponse> getSubmission(
            @PathVariable Long id) {

        return ResponseEntity.ok(submissionService.getSubmission(id));
    }

    @GetMapping("/prescriptions/{prescriptionId}/submissions")
    public ResponseEntity<List<PrescriptionSubmissionResponse>> getSubmissionsForPrescription(
            @PathVariable Long prescriptionId) {

        return ResponseEntity.ok(
                submissionService.getSubmissionsForPrescription(prescriptionId));
    }

    @GetMapping("/pharmacies/{pharmacyId}/prescription-submissions")
    public ResponseEntity<List<PrescriptionSubmissionResponse>> getSubmissionsForPharmacy(
            @PathVariable Long pharmacyId) {

        return ResponseEntity.ok(
                submissionService.getSubmissionsForPharmacy(pharmacyId));
    }

    @PatchMapping("/prescription-submissions/{id}/accept")
    public ResponseEntity<PrescriptionSubmissionResponse> accept(
            @PathVariable Long id) {

        return ResponseEntity.ok(submissionService.accept(id));
    }

    @PatchMapping("/prescription-submissions/{id}/reject")
    public ResponseEntity<PrescriptionSubmissionResponse> reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectSubmissionRequest request,
            @RequestParam Long actorUserId) {

        return ResponseEntity.ok(submissionService.reject(id, request, actorUserId));
    }

    @PatchMapping("/prescription-submissions/{id}/cancel")
    public ResponseEntity<PrescriptionSubmissionResponse> cancel(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelSubmissionRequest request,
            @RequestParam Long actorUserId) {

        return ResponseEntity.ok(submissionService.cancel(id, request, actorUserId));
    }
}