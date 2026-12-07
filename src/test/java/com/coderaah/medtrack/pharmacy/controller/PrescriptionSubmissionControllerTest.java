package com.coderaah.medtrack.pharmacy.controller;

import com.coderaah.medtrack.common.config.SecurityConfig;
import com.coderaah.medtrack.identity.exception.UserAccountNotFoundException;
import com.coderaah.medtrack.pharmacy.domain.PrescriptionSubmissionStatus;
import com.coderaah.medtrack.pharmacy.dto.PrescriptionSubmissionResponse;
import com.coderaah.medtrack.pharmacy.dto.RejectSubmissionRequest;
import com.coderaah.medtrack.pharmacy.dto.SubmitPrescriptionRequest;
import com.coderaah.medtrack.pharmacy.exception.ActiveSubmissionAlreadyExistsException;
import com.coderaah.medtrack.pharmacy.exception.InvalidSubmissionTransitionException;
import com.coderaah.medtrack.pharmacy.exception.PharmacyNotActiveException;
import com.coderaah.medtrack.pharmacy.exception.PharmacyNotFoundException;
import com.coderaah.medtrack.pharmacy.exception.PharmacyStaffAccessDeniedException;
import com.coderaah.medtrack.pharmacy.exception.PrescriptionNotSubmittableException;
import com.coderaah.medtrack.pharmacy.exception.PrescriptionSubmissionNotFoundException;
import com.coderaah.medtrack.pharmacy.service.PrescriptionSubmissionService;
import com.coderaah.medtrack.prescription.exception.PrescriptionNotFoundException;
import com.coderaah.medtrack.security.CurrentUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PrescriptionSubmissionController.class)
@Import({SecurityConfig.class, CurrentUser.class})
class PrescriptionSubmissionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PrescriptionSubmissionService submissionService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private JwtRequestPostProcessor doctor() {
        return jwt()
                .jwt(token -> token.subject("9"))
                .authorities(new SimpleGrantedAuthority("ROLE_DOCTOR"));
    }

    private JwtRequestPostProcessor pharmacyStaff() {
        return jwt()
                .jwt(token -> token.subject("9"))
                .authorities(new SimpleGrantedAuthority("ROLE_PHARMACY_STAFF"));
    }

    private JwtRequestPostProcessor patientUser() {
        return jwt()
                .jwt(token -> token.subject("9"))
                .authorities(new SimpleGrantedAuthority("ROLE_PATIENT"));
    }

    private static final String SUBMIT_JSON = """
            {
              "pharmacyId": 2
            }
            """;

    private PrescriptionSubmissionResponse response(Long id, PrescriptionSubmissionStatus status) {
        PrescriptionSubmissionResponse response = new PrescriptionSubmissionResponse();
        response.setId(id);
        response.setPrescriptionId(1L);
        response.setPharmacyId(2L);
        response.setStatus(status);
        response.setSubmittedAt(LocalDateTime.of(2026, 12, 3, 10, 0));
        return response;
    }

    @Test
    void submit_shouldReturn201AndLocation_whenRequestIsValid() throws Exception {

        when(submissionService.submit(eq(1L), any(SubmitPrescriptionRequest.class), eq(9L)))
                .thenReturn(response(5L, PrescriptionSubmissionStatus.SUBMITTED));

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .with(doctor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SUBMIT_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/prescription-submissions/5"))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.prescriptionId").value(1))
                .andExpect(jsonPath("$.pharmacyId").value(2))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    void submit_usesAuthenticatedUserAndIgnoresActorUserIdParameter() throws Exception {

        when(submissionService.submit(eq(1L), any(SubmitPrescriptionRequest.class), eq(9L)))
                .thenReturn(response(5L, PrescriptionSubmissionStatus.SUBMITTED));

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .with(doctor())
                        .param("actorUserId", "999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SUBMIT_JSON))
                .andExpect(status().isCreated());

        verify(submissionService).submit(eq(1L), any(SubmitPrescriptionRequest.class), eq(9L));
        verify(submissionService, never())
                .submit(eq(1L), any(SubmitPrescriptionRequest.class), eq(999L));
    }

    @Test
    void submit_shouldReturn401_whenNotAuthenticated() throws Exception {

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SUBMIT_JSON))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(submissionService);
    }

    @Test
    void submit_shouldReturn403_whenUserIsPatient() throws Exception {

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .with(patientUser())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SUBMIT_JSON))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submissionService);
    }

    @Test
    void submit_shouldReturn403_whenUserIsPharmacyStaff() throws Exception {

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .with(pharmacyStaff())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SUBMIT_JSON))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submissionService);
    }

    @Test
    void submit_shouldReturn400_whenPharmacyIdIsMissing() throws Exception {

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .with(doctor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(submissionService);
    }

    @Test
    void submit_shouldReturn404_whenPrescriptionDoesNotExist() throws Exception {

        when(submissionService.submit(eq(99L), any(SubmitPrescriptionRequest.class), eq(9L)))
                .thenThrow(new PrescriptionNotFoundException("Prescription not found: 99"));

        mockMvc.perform(post("/api/prescriptions/99/submissions")
                        .with(doctor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SUBMIT_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void submit_shouldReturn404_whenPharmacyDoesNotExist() throws Exception {

        when(submissionService.submit(eq(1L), any(SubmitPrescriptionRequest.class), eq(9L)))
                .thenThrow(new PharmacyNotFoundException("Pharmacy with id 99 not found"));

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .with(doctor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "pharmacyId": 99
                            }
                            """))
                .andExpect(status().isNotFound());
    }

    @Test
    void submit_shouldReturn404_whenAuthenticatedAccountDoesNotExist() throws Exception {

        when(submissionService.submit(eq(1L), any(SubmitPrescriptionRequest.class), eq(9L)))
                .thenThrow(new UserAccountNotFoundException("User account not found: 9"));

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .with(doctor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SUBMIT_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    void submit_shouldReturn409_whenPrescriptionIsNotSubmittable() throws Exception {

        when(submissionService.submit(eq(1L), any(SubmitPrescriptionRequest.class), eq(9L)))
                .thenThrow(new PrescriptionNotSubmittableException(
                        "Only an ISSUED prescription can be submitted, but the status is DRAFT"));

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .with(doctor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SUBMIT_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void submit_shouldReturn409_whenPharmacyIsNotActive() throws Exception {

        when(submissionService.submit(eq(1L), any(SubmitPrescriptionRequest.class), eq(9L)))
                .thenThrow(new PharmacyNotActiveException("Pharmacy 2 is not active"));

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .with(doctor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SUBMIT_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void submit_shouldReturn409_whenActiveSubmissionAlreadyExists() throws Exception {

        when(submissionService.submit(eq(1L), any(SubmitPrescriptionRequest.class), eq(9L)))
                .thenThrow(new ActiveSubmissionAlreadyExistsException(
                        "Prescription 1 already has an active submission"));

        mockMvc.perform(post("/api/prescriptions/1/submissions")
                        .with(doctor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SUBMIT_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void getSubmission_shouldReturnSubmission_forPharmacyStaff() throws Exception {

        when(submissionService.getSubmission(5L))
                .thenReturn(response(5L, PrescriptionSubmissionStatus.ACCEPTED));

        mockMvc.perform(get("/api/prescription-submissions/5")
                        .with(pharmacyStaff()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
    }

    @Test
    void getSubmission_shouldReturnSubmission_forDoctor() throws Exception {

        when(submissionService.getSubmission(5L))
                .thenReturn(response(5L, PrescriptionSubmissionStatus.SUBMITTED));

        mockMvc.perform(get("/api/prescription-submissions/5")
                        .with(doctor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void getSubmission_shouldReturn401_whenNotAuthenticated() throws Exception {

        mockMvc.perform(get("/api/prescription-submissions/5"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(submissionService);
    }

    @Test
    void getSubmission_shouldReturn403_whenUserIsPatient() throws Exception {

        mockMvc.perform(get("/api/prescription-submissions/5")
                        .with(patientUser()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submissionService);
    }

    @Test
    void getSubmission_shouldReturn404_whenItDoesNotExist() throws Exception {

        when(submissionService.getSubmission(99L))
                .thenThrow(new PrescriptionSubmissionNotFoundException(
                        "Prescription submission not found: 99"));

        mockMvc.perform(get("/api/prescription-submissions/99")
                        .with(pharmacyStaff()))
                .andExpect(status().isNotFound());
    }

    @Test
    void getSubmissionsForPrescription_shouldReturnList() throws Exception {

        when(submissionService.getSubmissionsForPrescription(1L))
                .thenReturn(List.of(
                        response(6L, PrescriptionSubmissionStatus.SUBMITTED),
                        response(5L, PrescriptionSubmissionStatus.REJECTED)));

        mockMvc.perform(get("/api/prescriptions/1/submissions")
                        .with(doctor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(6))
                .andExpect(jsonPath("$[1].status").value("REJECTED"));
    }

    @Test
    void getSubmissionsForPrescription_shouldReturn404_whenPrescriptionDoesNotExist() throws Exception {

        when(submissionService.getSubmissionsForPrescription(99L))
                .thenThrow(new PrescriptionNotFoundException("Prescription not found: 99"));

        mockMvc.perform(get("/api/prescriptions/99/submissions")
                        .with(doctor()))
                .andExpect(status().isNotFound());
    }

    @Test
    void getSubmissionsForPharmacy_shouldReturnList_forPharmacyStaff() throws Exception {

        when(submissionService.getSubmissionsForPharmacy(2L))
                .thenReturn(List.of(response(5L, PrescriptionSubmissionStatus.SUBMITTED)));

        mockMvc.perform(get("/api/pharmacies/2/prescription-submissions")
                        .with(pharmacyStaff()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].pharmacyId").value(2));
    }

    @Test
    void getSubmissionsForPharmacy_shouldReturn403_whenUserIsDoctor() throws Exception {

        mockMvc.perform(get("/api/pharmacies/2/prescription-submissions")
                        .with(doctor()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submissionService);
    }

    @Test
    void getSubmissionsForPharmacy_shouldReturn404_whenPharmacyDoesNotExist() throws Exception {

        when(submissionService.getSubmissionsForPharmacy(99L))
                .thenThrow(new PharmacyNotFoundException("Pharmacy with id 99 not found"));

        mockMvc.perform(get("/api/pharmacies/99/prescription-submissions")
                        .with(pharmacyStaff()))
                .andExpect(status().isNotFound());
    }

    @Test
    void accept_shouldReturnAcceptedSubmission_andUseAuthenticatedUser() throws Exception {

        PrescriptionSubmissionResponse accepted =
                response(5L, PrescriptionSubmissionStatus.ACCEPTED);
        accepted.setRespondedAt(LocalDateTime.of(2026, 12, 3, 11, 0));
        when(submissionService.accept(5L, 9L)).thenReturn(accepted);

        mockMvc.perform(patch("/api/prescription-submissions/5/accept")
                        .with(pharmacyStaff())
                        .param("actorUserId", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.respondedAt").exists());

        verify(submissionService).accept(5L, 9L);
        verify(submissionService, never()).accept(5L, 999L);
    }

    @Test
    void accept_shouldReturn401_whenNotAuthenticated() throws Exception {

        mockMvc.perform(patch("/api/prescription-submissions/5/accept"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(submissionService);
    }

    @Test
    void accept_shouldReturn403_whenUserIsDoctor() throws Exception {

        mockMvc.perform(patch("/api/prescription-submissions/5/accept")
                        .with(doctor()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submissionService);
    }

    @Test
    void accept_shouldReturn403_whenUserIsNotStaffOfThePharmacy() throws Exception {

        when(submissionService.accept(5L, 9L))
                .thenThrow(new PharmacyStaffAccessDeniedException(
                        "Only active staff of pharmacy 2 can respond to this submission"));

        mockMvc.perform(patch("/api/prescription-submissions/5/accept")
                        .with(pharmacyStaff()))
                .andExpect(status().isForbidden());
    }

    @Test
    void accept_shouldReturn409_whenTransitionIsInvalid() throws Exception {

        when(submissionService.accept(5L, 9L))
                .thenThrow(new InvalidSubmissionTransitionException(
                        "Cannot accept a submission with status REJECTED"));

        mockMvc.perform(patch("/api/prescription-submissions/5/accept")
                        .with(pharmacyStaff()))
                .andExpect(status().isConflict());
    }

    @Test
    void accept_shouldReturn404_whenSubmissionDoesNotExist() throws Exception {

        when(submissionService.accept(99L, 9L))
                .thenThrow(new PrescriptionSubmissionNotFoundException(
                        "Prescription submission not found: 99"));

        mockMvc.perform(patch("/api/prescription-submissions/99/accept")
                        .with(pharmacyStaff()))
                .andExpect(status().isNotFound());
    }


    @Test
    void reject_shouldReturnRejectedSubmission_whenReasonIsGiven() throws Exception {

        PrescriptionSubmissionResponse rejected =
                response(5L, PrescriptionSubmissionStatus.REJECTED);
        rejected.setRejectionReason("Out of stock");
        when(submissionService.reject(eq(5L), any(RejectSubmissionRequest.class), eq(9L)))
                .thenReturn(rejected);

        mockMvc.perform(patch("/api/prescription-submissions/5/reject")
                        .with(pharmacyStaff())
                        .param("actorUserId", "999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "rejectionReason": "Out of stock"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Out of stock"));

        verify(submissionService, never())
                .reject(eq(5L), any(RejectSubmissionRequest.class), eq(999L));
    }

    @Test
    void reject_shouldReturn400_whenReasonIsBlank() throws Exception {

        mockMvc.perform(patch("/api/prescription-submissions/5/reject")
                        .with(pharmacyStaff())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "rejectionReason": "   "
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(submissionService);
    }

    @Test
    void reject_shouldReturn400_whenReasonIsMissing() throws Exception {

        mockMvc.perform(patch("/api/prescription-submissions/5/reject")
                        .with(pharmacyStaff())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(submissionService);
    }

    @Test
    void reject_shouldReturn403_whenUserIsDoctor() throws Exception {

        mockMvc.perform(patch("/api/prescription-submissions/5/reject")
                        .with(doctor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "rejectionReason": "Out of stock"
                            }
                            """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submissionService);
    }

    @Test
    void reject_shouldReturn403_whenUserIsNotStaffOfThePharmacy() throws Exception {

        when(submissionService.reject(eq(5L), any(RejectSubmissionRequest.class), eq(9L)))
                .thenThrow(new PharmacyStaffAccessDeniedException(
                        "Only active staff of pharmacy 2 can respond to this submission"));

        mockMvc.perform(patch("/api/prescription-submissions/5/reject")
                        .with(pharmacyStaff())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "rejectionReason": "Out of stock"
                            }
                            """))
                .andExpect(status().isForbidden());
    }

    @Test
    void reject_shouldReturn409_whenTransitionIsInvalid() throws Exception {

        when(submissionService.reject(eq(5L), any(RejectSubmissionRequest.class), eq(9L)))
                .thenThrow(new InvalidSubmissionTransitionException(
                        "Cannot reject a submission with status ACCEPTED"));

        mockMvc.perform(patch("/api/prescription-submissions/5/reject")
                        .with(pharmacyStaff())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "rejectionReason": "Too late"
                            }
                            """))
                .andExpect(status().isConflict());
    }


    @Test
    void cancel_shouldReturnCancelledSubmission_withReason() throws Exception {

        when(submissionService.cancel(eq(5L), any(), eq(9L)))
                .thenReturn(response(5L, PrescriptionSubmissionStatus.CANCELLED));

        mockMvc.perform(patch("/api/prescription-submissions/5/cancel")
                        .with(doctor())
                        .param("actorUserId", "999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                              "reason": "Wrong pharmacy"
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        verify(submissionService).cancel(eq(5L), any(), eq(9L));
        verify(submissionService, never()).cancel(eq(5L), any(), eq(999L));
    }

    @Test
    void cancel_shouldWorkWithoutRequestBody() throws Exception {

        when(submissionService.cancel(eq(5L), any(), eq(9L)))
                .thenReturn(response(5L, PrescriptionSubmissionStatus.CANCELLED));

        mockMvc.perform(patch("/api/prescription-submissions/5/cancel")
                        .with(doctor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancel_shouldReturn401_whenNotAuthenticated() throws Exception {

        mockMvc.perform(patch("/api/prescription-submissions/5/cancel"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(submissionService);
    }

    @Test
    void cancel_shouldReturn403_whenUserIsPharmacyStaff() throws Exception {

        mockMvc.perform(patch("/api/prescription-submissions/5/cancel")
                        .with(pharmacyStaff()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(submissionService);
    }

    @Test
    void cancel_shouldReturn409_whenSubmissionIsAlreadyAccepted() throws Exception {

        when(submissionService.cancel(eq(5L), any(), eq(9L)))
                .thenThrow(new InvalidSubmissionTransitionException(
                        "Cannot cancel a submission with status ACCEPTED"));

        mockMvc.perform(patch("/api/prescription-submissions/5/cancel")
                        .with(doctor()))
                .andExpect(status().isConflict());
    }

    @Test
    void cancel_shouldReturn404_whenSubmissionDoesNotExist() throws Exception {

        when(submissionService.cancel(eq(99L), any(), eq(9L)))
                .thenThrow(new PrescriptionSubmissionNotFoundException(
                        "Prescription submission not found: 99"));

        mockMvc.perform(patch("/api/prescription-submissions/99/cancel")
                        .with(doctor()))
                .andExpect(status().isNotFound());
    }
}