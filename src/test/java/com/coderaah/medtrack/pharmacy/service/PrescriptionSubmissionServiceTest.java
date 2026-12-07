package com.coderaah.medtrack.pharmacy.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.coderaah.medtrack.identity.domain.UserAccount;
import com.coderaah.medtrack.identity.exception.UserAccountNotFoundException;
import com.coderaah.medtrack.identity.repository.UserAccountRepository;
import com.coderaah.medtrack.pharmacy.domain.Pharmacy;
import com.coderaah.medtrack.pharmacy.domain.PrescriptionSubmission;
import com.coderaah.medtrack.pharmacy.domain.PrescriptionSubmissionStatus;
import com.coderaah.medtrack.pharmacy.dto.CancelSubmissionRequest;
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
import com.coderaah.medtrack.pharmacy.repository.PharmacyRepository;
import com.coderaah.medtrack.pharmacy.repository.PharmacyStaffMembershipRepository;
import com.coderaah.medtrack.pharmacy.repository.PrescriptionSubmissionRepository;
import com.coderaah.medtrack.prescription.domain.Prescription;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatus;
import com.coderaah.medtrack.prescription.domain.PrescriptionStatusHistory;
import com.coderaah.medtrack.prescription.exception.PrescriptionNotFoundException;
import com.coderaah.medtrack.prescription.repository.PrescriptionRepository;
import com.coderaah.medtrack.prescription.repository.PrescriptionStatusHistoryRepository;
import com.coderaah.medtrack.prescription.service.PrescriptionStatusTransitionService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PrescriptionSubmissionServiceTest {

    @Mock
    private PrescriptionSubmissionRepository submissionRepository;

    @Mock
    private PrescriptionRepository prescriptionRepository;

    @Mock
    private PharmacyRepository pharmacyRepository;

    @Mock
    private PharmacyStaffMembershipRepository membershipRepository;

    @Mock
    private PrescriptionStatusHistoryRepository historyRepository;

    @Mock
    private UserAccountRepository userAccountRepository;

    private PrescriptionSubmissionService service;

    private Prescription prescription;
    private Pharmacy pharmacy;
    private UserAccount actor;

    @BeforeEach
    void setUp() {
        PrescriptionStatusTransitionService transitionService =
                new PrescriptionStatusTransitionService(
                        prescriptionRepository, historyRepository, userAccountRepository);

        service = new PrescriptionSubmissionService(
                submissionRepository, prescriptionRepository,
                pharmacyRepository, membershipRepository, transitionService);

        prescription = new Prescription();
        prescription.setId(1L);
        prescription.setStatus(PrescriptionStatus.ISSUED);

        pharmacy = new Pharmacy("Test Pharmacy", "LIC-1");
        pharmacy.setId(2L);

        actor = mock(UserAccount.class);

        // User 9 is active staff of pharmacy 2
        lenient().when(membershipRepository
                        .existsByUserAccount_IdAndPharmacy_IdAndActiveTrue(9L, 2L))
                .thenReturn(true);

        lenient().when(prescriptionRepository.save(any(Prescription.class)))
                .then(returnsFirstArg());
        lenient().when(submissionRepository.save(any(PrescriptionSubmission.class)))
                .then(invocation -> {
                    PrescriptionSubmission saved = invocation.getArgument(0);
                    if (saved.getId() == null) {
                        saved.setId(5L);
                    }
                    return saved;
                });
    }

    private SubmitPrescriptionRequest submitRequest(Long pharmacyId) {
        SubmitPrescriptionRequest request = new SubmitPrescriptionRequest();
        request.setPharmacyId(pharmacyId);
        return request;
    }

    private void stubValidSubmit() {
        when(prescriptionRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(prescription));
        when(pharmacyRepository.findById(2L)).thenReturn(Optional.of(pharmacy));
    }

    private PrescriptionSubmission submissionWithStatus(PrescriptionSubmissionStatus status) {
        PrescriptionSubmission submission = new PrescriptionSubmission(
                prescription, pharmacy, status, LocalDateTime.now().minusHours(1));
        submission.setId(5L);
        return submission;
    }

    // ---------- submit ----------

    @Test
    void submit_issuedPrescription_createsSubmissionAndSetsPrescriptionSubmitted() {
        stubValidSubmit();
        when(submissionRepository.existsByPrescription_IdAndStatusIn(any(), anyCollection()))
                .thenReturn(false);
        when(userAccountRepository.findById(9L)).thenReturn(Optional.of(actor));

        PrescriptionSubmissionResponse response = service.submit(1L, submitRequest(2L), 9L);

        assertThat(response.getStatus()).isEqualTo(PrescriptionSubmissionStatus.SUBMITTED);
        assertThat(response.getPrescriptionId()).isEqualTo(1L);
        assertThat(response.getPharmacyId()).isEqualTo(2L);
        assertThat(response.getSubmittedAt()).isNotNull();
        assertThat(response.getRespondedAt()).isNull();
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.SUBMITTED);

        ArgumentCaptor<PrescriptionStatusHistory> captor =
                ArgumentCaptor.forClass(PrescriptionStatusHistory.class);
        verify(historyRepository).save(captor.capture());
        assertThat(captor.getValue().getOldStatus()).isEqualTo(PrescriptionStatus.ISSUED);
        assertThat(captor.getValue().getNewStatus()).isEqualTo(PrescriptionStatus.SUBMITTED);
        assertThat(captor.getValue().getChangedByUser()).isSameAs(actor);
    }

    @ParameterizedTest
    @EnumSource(value = PrescriptionStatus.class,
            names = {"DRAFT", "SUBMITTED", "PARTIALLY_FULFILLED", "FULFILLED", "CANCELLED", "EXPIRED"})
    void submit_notIssuedPrescription_isRejected(PrescriptionStatus status) {
        prescription.setStatus(status);
        stubValidSubmit();

        assertThatThrownBy(() -> service.submit(1L, submitRequest(2L), 9L))
                .isInstanceOf(PrescriptionNotSubmittableException.class);

        verify(submissionRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void submit_expiredIssuedPrescription_isRejected() {
        prescription.setExpiresAt(LocalDate.now().minusDays(1));
        stubValidSubmit();

        assertThatThrownBy(() -> service.submit(1L, submitRequest(2L), 9L))
                .isInstanceOf(PrescriptionNotSubmittableException.class)
                .hasMessageContaining("expired");

        verify(submissionRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.ISSUED);
    }

    @Test
    void submit_unknownPrescription_throwsNotFound() {
        when(prescriptionRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.submit(99L, submitRequest(2L), 9L))
                .isInstanceOf(PrescriptionNotFoundException.class);

        verify(submissionRepository, never()).save(any());
    }

    @Test
    void submit_unknownPharmacy_throwsNotFound() {
        when(prescriptionRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(prescription));
        when(pharmacyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.submit(1L, submitRequest(99L), 9L))
                .isInstanceOf(PharmacyNotFoundException.class);

        verify(submissionRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void submit_inactivePharmacy_isRejected() {
        pharmacy.setActive(false);
        stubValidSubmit();

        assertThatThrownBy(() -> service.submit(1L, submitRequest(2L), 9L))
                .isInstanceOf(PharmacyNotActiveException.class);

        verify(submissionRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.ISSUED);
    }

    @Test
    void submit_whenActiveSubmissionExists_isRejected() {
        stubValidSubmit();
        when(submissionRepository.existsByPrescription_IdAndStatusIn(any(), anyCollection()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.submit(1L, submitRequest(2L), 9L))
                .isInstanceOf(ActiveSubmissionAlreadyExistsException.class);

        verify(submissionRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.ISSUED);
    }

    @Test
    void submit_unknownActor_isRejectedAndSavesNothing() {
        stubValidSubmit();
        when(submissionRepository.existsByPrescription_IdAndStatusIn(any(), anyCollection()))
                .thenReturn(false);
        when(userAccountRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.submit(1L, submitRequest(2L), 999L))
                .isInstanceOf(UserAccountNotFoundException.class);

        verify(submissionRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.ISSUED);
    }

    // ---------- read ----------

    @Test
    void getSubmission_existing_returnsSubmission() {
        when(submissionRepository.findById(5L))
                .thenReturn(Optional.of(submissionWithStatus(PrescriptionSubmissionStatus.ACCEPTED)));

        PrescriptionSubmissionResponse response = service.getSubmission(5L);

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getStatus()).isEqualTo(PrescriptionSubmissionStatus.ACCEPTED);
    }

    @Test
    void getSubmission_unknown_throwsNotFound() {
        when(submissionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getSubmission(99L))
                .isInstanceOf(PrescriptionSubmissionNotFoundException.class);
    }

    @Test
    void getSubmissionsForPrescription_returnsHistoryIncludingRejected() {
        when(prescriptionRepository.existsById(1L)).thenReturn(true);
        when(submissionRepository.findByPrescription_IdOrderBySubmittedAtDesc(1L))
                .thenReturn(List.of(
                        submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED),
                        submissionWithStatus(PrescriptionSubmissionStatus.REJECTED)));

        List<PrescriptionSubmissionResponse> result = service.getSubmissionsForPrescription(1L);

        assertThat(result).hasSize(2);
        assertThat(result.get(1).getStatus()).isEqualTo(PrescriptionSubmissionStatus.REJECTED);
    }

    @Test
    void getSubmissionsForPrescription_unknownPrescription_throwsNotFound() {
        when(prescriptionRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.getSubmissionsForPrescription(99L))
                .isInstanceOf(PrescriptionNotFoundException.class);

        verify(submissionRepository, never()).findByPrescription_IdOrderBySubmittedAtDesc(any());
    }

    @Test
    void getSubmissionsForPharmacy_returnsSubmissions() {
        when(pharmacyRepository.existsById(2L)).thenReturn(true);
        when(submissionRepository.findByPharmacy_IdOrderBySubmittedAtDesc(2L))
                .thenReturn(List.of(submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED)));

        assertThat(service.getSubmissionsForPharmacy(2L)).hasSize(1);
    }

    @Test
    void getSubmissionsForPharmacy_unknownPharmacy_throwsNotFound() {
        when(pharmacyRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.getSubmissionsForPharmacy(99L))
                .isInstanceOf(PharmacyNotFoundException.class);

        verify(submissionRepository, never()).findByPharmacy_IdOrderBySubmittedAtDesc(any());
    }

    // ---------- accept ----------

    @Test
    void accept_submittedSubmission_setsAcceptedAndRespondedAt() {
        prescription.setStatus(PrescriptionStatus.SUBMITTED);
        when(submissionRepository.findById(5L))
                .thenReturn(Optional.of(submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED)));

        PrescriptionSubmissionResponse response = service.accept(5L, 9L);

        assertThat(response.getStatus()).isEqualTo(PrescriptionSubmissionStatus.ACCEPTED);
        assertThat(response.getRespondedAt()).isNotNull();
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.SUBMITTED);
        verify(historyRepository, never()).save(any());
    }

    @Test
    void accept_expiredPrescription_isRejected() {
        prescription.setStatus(PrescriptionStatus.SUBMITTED);
        prescription.setExpiresAt(LocalDate.now().minusDays(1));
        PrescriptionSubmission submission =
                submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED);
        when(submissionRepository.findById(5L)).thenReturn(Optional.of(submission));

        assertThatThrownBy(() -> service.accept(5L, 9L))
                .isInstanceOf(InvalidSubmissionTransitionException.class)
                .hasMessageContaining("expired");

        assertThat(submission.getStatus()).isEqualTo(PrescriptionSubmissionStatus.SUBMITTED);
        assertThat(submission.getRespondedAt()).isNull();
        verify(submissionRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = PrescriptionSubmissionStatus.class,
            names = {"ACCEPTED", "REJECTED", "CANCELLED"})
    void accept_notSubmittedSubmission_isRejected(PrescriptionSubmissionStatus status) {
        when(submissionRepository.findById(5L))
                .thenReturn(Optional.of(submissionWithStatus(status)));

        assertThatThrownBy(() -> service.accept(5L, 9L))
                .isInstanceOf(InvalidSubmissionTransitionException.class);

        verify(submissionRepository, never()).save(any());
    }

    @Test
    void accept_unknownSubmission_throwsNotFound() {
        when(submissionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.accept(99L, 9L))
                .isInstanceOf(PrescriptionSubmissionNotFoundException.class);
    }

    @Test
    void accept_userIsNotStaffOfPharmacy_isDenied() {
        PrescriptionSubmission submission =
                submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED);
        when(submissionRepository.findById(5L)).thenReturn(Optional.of(submission));

        // User 8 has no active membership for pharmacy 2
        assertThatThrownBy(() -> service.accept(5L, 8L))
                .isInstanceOf(PharmacyStaffAccessDeniedException.class);

        assertThat(submission.getStatus()).isEqualTo(PrescriptionSubmissionStatus.SUBMITTED);
        assertThat(submission.getRespondedAt()).isNull();
        verify(submissionRepository, never()).save(any());
    }

    // ---------- reject ----------

    @Test
    void reject_submittedSubmission_returnsPrescriptionToIssuedAndRecordsReason() {
        prescription.setStatus(PrescriptionStatus.SUBMITTED);
        when(submissionRepository.findById(5L))
                .thenReturn(Optional.of(submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED)));
        when(userAccountRepository.findById(9L)).thenReturn(Optional.of(actor));

        RejectSubmissionRequest request = new RejectSubmissionRequest();
        request.setRejectionReason("  Out of stock  ");

        PrescriptionSubmissionResponse response = service.reject(5L, request, 9L);

        assertThat(response.getStatus()).isEqualTo(PrescriptionSubmissionStatus.REJECTED);
        assertThat(response.getRejectionReason()).isEqualTo("Out of stock");
        assertThat(response.getRespondedAt()).isNotNull();
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.ISSUED);

        ArgumentCaptor<PrescriptionStatusHistory> captor =
                ArgumentCaptor.forClass(PrescriptionStatusHistory.class);
        verify(historyRepository).save(captor.capture());
        assertThat(captor.getValue().getOldStatus()).isEqualTo(PrescriptionStatus.SUBMITTED);
        assertThat(captor.getValue().getNewStatus()).isEqualTo(PrescriptionStatus.ISSUED);
        assertThat(captor.getValue().getReason()).contains("Out of stock");
        assertThat(captor.getValue().getChangedByUser()).isSameAs(actor);
    }

    @Test
    void reject_blankReason_isRejected() {
        when(submissionRepository.findById(5L))
                .thenReturn(Optional.of(submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED)));

        RejectSubmissionRequest request = new RejectSubmissionRequest();
        request.setRejectionReason("   ");

        assertThatThrownBy(() -> service.reject(5L, request, 9L))
                .isInstanceOf(InvalidSubmissionTransitionException.class);

        verify(submissionRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = PrescriptionSubmissionStatus.class,
            names = {"ACCEPTED", "REJECTED", "CANCELLED"})
    void reject_notSubmittedSubmission_isRejected(PrescriptionSubmissionStatus status) {
        when(submissionRepository.findById(5L))
                .thenReturn(Optional.of(submissionWithStatus(status)));

        RejectSubmissionRequest request = new RejectSubmissionRequest();
        request.setRejectionReason("Too late");

        assertThatThrownBy(() -> service.reject(5L, request, 9L))
                .isInstanceOf(InvalidSubmissionTransitionException.class);

        verify(submissionRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void reject_unknownActor_savesNothing() {
        PrescriptionSubmission submission =
                submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED);
        prescription.setStatus(PrescriptionStatus.SUBMITTED);
        when(submissionRepository.findById(5L)).thenReturn(Optional.of(submission));
        // Passes the staff check, but the account itself does not exist
        when(membershipRepository
                .existsByUserAccount_IdAndPharmacy_IdAndActiveTrue(999L, 2L))
                .thenReturn(true);
        when(userAccountRepository.findById(999L)).thenReturn(Optional.empty());

        RejectSubmissionRequest request = new RejectSubmissionRequest();
        request.setRejectionReason("Out of stock");

        assertThatThrownBy(() -> service.reject(5L, request, 999L))
                .isInstanceOf(UserAccountNotFoundException.class);

        assertThat(submission.getStatus()).isEqualTo(PrescriptionSubmissionStatus.SUBMITTED);
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.SUBMITTED);
        verify(historyRepository, never()).save(any());
    }

    @Test
    void reject_userIsNotStaffOfPharmacy_isDenied() {
        PrescriptionSubmission submission =
                submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED);
        prescription.setStatus(PrescriptionStatus.SUBMITTED);
        when(submissionRepository.findById(5L)).thenReturn(Optional.of(submission));

        RejectSubmissionRequest request = new RejectSubmissionRequest();
        request.setRejectionReason("Out of stock");

        // User 8 has no active membership for pharmacy 2
        assertThatThrownBy(() -> service.reject(5L, request, 8L))
                .isInstanceOf(PharmacyStaffAccessDeniedException.class);

        assertThat(submission.getStatus()).isEqualTo(PrescriptionSubmissionStatus.SUBMITTED);
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.SUBMITTED);
        verify(submissionRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    // ---------- cancel ----------

    @Test
    void cancel_submittedSubmission_returnsPrescriptionToIssued() {
        prescription.setStatus(PrescriptionStatus.SUBMITTED);
        when(submissionRepository.findById(5L))
                .thenReturn(Optional.of(submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED)));
        when(userAccountRepository.findById(9L)).thenReturn(Optional.of(actor));

        CancelSubmissionRequest request = new CancelSubmissionRequest();
        request.setReason("Wrong pharmacy");

        PrescriptionSubmissionResponse response = service.cancel(5L, request, 9L);

        assertThat(response.getStatus()).isEqualTo(PrescriptionSubmissionStatus.CANCELLED);
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.ISSUED);

        ArgumentCaptor<PrescriptionStatusHistory> captor =
                ArgumentCaptor.forClass(PrescriptionStatusHistory.class);
        verify(historyRepository).save(captor.capture());
        assertThat(captor.getValue().getNewStatus()).isEqualTo(PrescriptionStatus.ISSUED);
        assertThat(captor.getValue().getReason()).contains("Wrong pharmacy");
        assertThat(captor.getValue().getChangedByUser()).isSameAs(actor);
    }

    @Test
    void cancel_withoutRequestBody_usesDefaultReason() {
        prescription.setStatus(PrescriptionStatus.SUBMITTED);
        when(submissionRepository.findById(5L))
                .thenReturn(Optional.of(submissionWithStatus(PrescriptionSubmissionStatus.SUBMITTED)));
        when(userAccountRepository.findById(9L)).thenReturn(Optional.of(actor));

        PrescriptionSubmissionResponse response = service.cancel(5L, null, 9L);

        assertThat(response.getStatus()).isEqualTo(PrescriptionSubmissionStatus.CANCELLED);

        ArgumentCaptor<PrescriptionStatusHistory> captor =
                ArgumentCaptor.forClass(PrescriptionStatusHistory.class);
        verify(historyRepository).save(captor.capture());
        assertThat(captor.getValue().getReason()).isEqualTo("Submission cancelled");
    }

    @ParameterizedTest
    @EnumSource(value = PrescriptionSubmissionStatus.class,
            names = {"ACCEPTED", "REJECTED", "CANCELLED"})
    void cancel_notSubmittedSubmission_isRejected(PrescriptionSubmissionStatus status) {
        when(submissionRepository.findById(5L))
                .thenReturn(Optional.of(submissionWithStatus(status)));

        assertThatThrownBy(() -> service.cancel(5L, null, 9L))
                .isInstanceOf(InvalidSubmissionTransitionException.class);

        verify(submissionRepository, never()).save(any());
        verify(historyRepository, never()).save(any());
    }

    @Test
    void cancel_unknownSubmission_throwsNotFound() {
        when(submissionRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancel(99L, null, 9L))
                .isInstanceOf(PrescriptionSubmissionNotFoundException.class);
    }

    // ---------- Neuer Einreichungsversuch nach Ablehnung ----------

    @Test
    void submit_afterRejection_isPossibleAgain() {
        stubValidSubmit();
        when(submissionRepository.existsByPrescription_IdAndStatusIn(any(), anyCollection()))
                .thenReturn(false);
        when(userAccountRepository.findById(9L)).thenReturn(Optional.of(actor));

        PrescriptionSubmissionResponse response = service.submit(1L, submitRequest(2L), 9L);

        assertThat(response.getStatus()).isEqualTo(PrescriptionSubmissionStatus.SUBMITTED);
        assertThat(prescription.getStatus()).isEqualTo(PrescriptionStatus.SUBMITTED);
    }
}