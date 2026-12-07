package com.coderaah.medtrack.common.exception;

import com.coderaah.medtrack.pharmacy.exception.*;
import com.coderaah.medtrack.security.exception.InvalidCredentialsException;
import com.coderaah.medtrack.visit.exception.InvalidAppointmentForVisitException;
import com.coderaah.medtrack.visit.exception.InvalidVisitStatusException;
import com.coderaah.medtrack.visit.exception.VisitAlreadyExistsException;
import com.coderaah.medtrack.visit.exception.VisitNotFoundException;
import com.coderaah.medtrack.appointment.exception.AppointmentNotFoundException;
import com.coderaah.medtrack.appointment.exception.AppointmentOverlapException;
import com.coderaah.medtrack.appointment.exception.CancellationReasonRequiredException;
import com.coderaah.medtrack.appointment.exception.DoctorNotActiveException;
import com.coderaah.medtrack.appointment.exception.DoctorNotAvailableException;
import com.coderaah.medtrack.appointment.exception.InvalidAppointmentTimeException;
import com.coderaah.medtrack.appointment.exception.InvalidStatusTransitionException;
import com.coderaah.medtrack.doctor.exception.ActiveFamilyDoctorAlreadyExistsException;
import com.coderaah.medtrack.doctor.exception.AvailabilityRuleNotFoundException;
import com.coderaah.medtrack.doctor.exception.CannotCancelPastScheduleException;
import com.coderaah.medtrack.doctor.exception.DoctorNotFoundException;
import com.coderaah.medtrack.doctor.exception.DoctorPersonNotFoundException;
import com.coderaah.medtrack.doctor.exception.DoctorSpecialtyNotFoundException;
import com.coderaah.medtrack.doctor.exception.DuplicateDoctorPersonException;
import com.coderaah.medtrack.doctor.exception.DuplicateDoctorSpecialtyException;
import com.coderaah.medtrack.doctor.exception.DuplicateLicenseNumberException;
import com.coderaah.medtrack.doctor.exception.DuplicateSpecialtyCodeException;
import com.coderaah.medtrack.doctor.exception.DuplicateSpecialtyNameException;
import com.coderaah.medtrack.doctor.exception.InvalidDoctorRequestException;
import com.coderaah.medtrack.doctor.exception.InvalidScheduleTimeRangeException;
import com.coderaah.medtrack.doctor.exception.PatientDoctorRelationshipNotFoundException;
import com.coderaah.medtrack.doctor.exception.RelationshipAlreadyEndedException;
import com.coderaah.medtrack.doctor.exception.ScheduleExceptionNotFoundException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import com.coderaah.medtrack.doctor.exception.SpecialtyNotFoundException;

import com.coderaah.medtrack.identity.exception.UserAccountNotFoundException;
import com.coderaah.medtrack.identity.exception.DuplicateUserAccountException;
import com.coderaah.medtrack.identity.exception.PersonNotFoundException;
import com.coderaah.medtrack.identity.exception.InvalidUserAccountRequestException;
import com.coderaah.medtrack.identity.exception.UserRoleAlreadyAssignedException;
import com.coderaah.medtrack.identity.exception.UserRoleNotAssignedException;

import com.coderaah.medtrack.medication.exception.MedicationNotFoundException;
import com.coderaah.medtrack.patient.exception.AllergyNotFoundException;
import com.coderaah.medtrack.patient.exception.ConditionNotFoundException;
import com.coderaah.medtrack.patient.exception.DuplicateMedicalRecordNumberException;
import com.coderaah.medtrack.patient.exception.PatientNotFoundException;
import com.coderaah.medtrack.prescription.exception.PrescriptionNotFoundException;
import com.coderaah.medtrack.prescription.exception.PrescriptionItemNotFoundException;
import com.coderaah.medtrack.prescription.exception.InvalidPrescriptionOperationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MethodArgumentNotValidException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<String> handleInvalidCredentials(
            InvalidCredentialsException exception) {

        return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(exception.getMessage());
    }
    @ExceptionHandler(AvailabilityRuleNotFoundException.class)
    public ResponseEntity<String> handleAvailabilityRuleNotFound(
            AvailabilityRuleNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(ScheduleExceptionNotFoundException.class)
    public ResponseEntity<String> handleScheduleExceptionNotFound(
            ScheduleExceptionNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InvalidScheduleTimeRangeException.class)
    public ResponseEntity<String> handleInvalidScheduleTimeRange(
            InvalidScheduleTimeRangeException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(exception.getMessage());
    }

    @ExceptionHandler(CannotCancelPastScheduleException.class)
    public ResponseEntity<String> handleCannotCancelPastSchedule(
            CannotCancelPastScheduleException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DoctorNotFoundException.class)
    public ResponseEntity<String> handleDoctorNotFound(
            DoctorNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DoctorPersonNotFoundException.class)
    public ResponseEntity<String> handleDoctorPersonNotFound(
            DoctorPersonNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DuplicateDoctorPersonException.class)
    public ResponseEntity<String> handleDuplicateDoctorPerson(
            DuplicateDoctorPersonException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DuplicateLicenseNumberException.class)
    public ResponseEntity<String> handleDuplicateLicenseNumber(
            DuplicateLicenseNumberException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InvalidDoctorRequestException.class)
    public ResponseEntity<String> handleInvalidDoctorRequest(
            InvalidDoctorRequestException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PatientNotFoundException.class)
    public ResponseEntity<String> handlePatientNotFound(
            PatientNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DuplicateMedicalRecordNumberException.class)
    public ResponseEntity<String> handleDuplicateMedicalRecordNumber(
            DuplicateMedicalRecordNumberException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PharmacyNotFoundException.class)
    public ResponseEntity<String> handlePharmacyNotFound(
            PharmacyNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DuplicatePharmacyLicenseNumberException.class)
    public ResponseEntity<String> handleDuplicatePharmacyLicenseNumber(
            DuplicatePharmacyLicenseNumberException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(SpecialtyNotFoundException.class)
    public ResponseEntity<String> handleSpecialtyNotFound(
            SpecialtyNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DuplicateSpecialtyCodeException.class)
    public ResponseEntity<String> handleDuplicateSpecialtyCode(
            DuplicateSpecialtyCodeException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DuplicateSpecialtyNameException.class)
    public ResponseEntity<String> handleDuplicateSpecialtyName(
            DuplicateSpecialtyNameException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DuplicateDoctorSpecialtyException.class)
    public ResponseEntity<String> handleDuplicateDoctorSpecialty(
            DuplicateDoctorSpecialtyException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DoctorSpecialtyNotFoundException.class)
    public ResponseEntity<String> handleDoctorSpecialtyNotFound(
            DoctorSpecialtyNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PatientDoctorRelationshipNotFoundException.class)
    public ResponseEntity<String> handlePatientDoctorRelationshipNotFound(
            PatientDoctorRelationshipNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(ActiveFamilyDoctorAlreadyExistsException.class)
    public ResponseEntity<String> handleActiveFamilyDoctorAlreadyExists(
            ActiveFamilyDoctorAlreadyExistsException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(RelationshipAlreadyEndedException.class)
    public ResponseEntity<String> handleRelationshipAlreadyEnded(
            RelationshipAlreadyEndedException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(AllergyNotFoundException.class)
    public ResponseEntity<String> handleAllergyNotFound(
            AllergyNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(ConditionNotFoundException.class)
    public ResponseEntity<String> handleConditionNotFound(
            ConditionNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(MedicationNotFoundException.class)
    public ResponseEntity<String> handleMedicationNotFound(
            MedicationNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<String> handleMethodArgumentTypeMismatch(
            MethodArgumentTypeMismatchException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body("Invalid value for parameter '"
                        + exception.getName()
                        + "': "
                        + exception.getValue());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<String> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception) {

        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error ->
                        error.getField() + ": " + error.getDefaultMessage())
                .findFirst()
                .orElse("Invalid request");

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(message);
    }

    @ExceptionHandler(AppointmentNotFoundException.class)
    public ResponseEntity<String> handleAppointmentNotFound(
            AppointmentNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(UserAccountNotFoundException.class)
    public ResponseEntity<String> handleUserAccountNotFound(
            UserAccountNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PersonNotFoundException.class)
    public ResponseEntity<String> handlePersonNotFound(
            PersonNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DuplicateUserAccountException.class)
    public ResponseEntity<String> handleDuplicateUserAccount(
            DuplicateUserAccountException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InvalidUserAccountRequestException.class)
    public ResponseEntity<String> handleInvalidUserAccountRequest(
            InvalidUserAccountRequestException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(exception.getMessage());
    }

    @ExceptionHandler(UserRoleAlreadyAssignedException.class)
    public ResponseEntity<String> handleUserRoleAlreadyAssigned(
            UserRoleAlreadyAssignedException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(UserRoleNotAssignedException.class)
    public ResponseEntity<String> handleUserRoleNotAssigned(
            UserRoleNotAssignedException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InvalidAppointmentTimeException.class)
    public ResponseEntity<String> handleInvalidAppointmentTime(
            InvalidAppointmentTimeException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(exception.getMessage());
    }

    @ExceptionHandler(CancellationReasonRequiredException.class)
    public ResponseEntity<String> handleCancellationReasonRequired(
            CancellationReasonRequiredException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DoctorNotActiveException.class)
    public ResponseEntity<String> handleDoctorNotActive(
            DoctorNotActiveException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DoctorNotAvailableException.class)
    public ResponseEntity<String> handleDoctorNotAvailable(
            DoctorNotAvailableException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(AppointmentOverlapException.class)
    public ResponseEntity<String> handleAppointmentOverlap(
            AppointmentOverlapException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InvalidStatusTransitionException.class)
    public ResponseEntity<String> handleInvalidStatusTransition(
            InvalidStatusTransitionException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(VisitNotFoundException.class)
    public ResponseEntity<String> handleVisitNotFound(
            VisitNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InvalidVisitStatusException.class)
    public ResponseEntity<String> handleInvalidVisitStatus(
            InvalidVisitStatusException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(VisitAlreadyExistsException.class)
    public ResponseEntity<String> handleVisitAlreadyExists(
            VisitAlreadyExistsException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InvalidAppointmentForVisitException.class)
    public ResponseEntity<String> handleInvalidAppointmentForVisit(
            InvalidAppointmentForVisitException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PrescriptionNotFoundException.class)
    public ResponseEntity<String> handlePrescriptionNotFound(
            PrescriptionNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PrescriptionItemNotFoundException.class)
    public ResponseEntity<String> handlePrescriptionItemNotFound(
            PrescriptionItemNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InvalidPrescriptionOperationException.class)
    public ResponseEntity<String> handleInvalidPrescriptionOperation(
            InvalidPrescriptionOperationException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InventoryItemNotFoundException.class)
    public ResponseEntity<String> handleInventoryItemNotFound(
            InventoryItemNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(DuplicateInventoryItemException.class)
    public ResponseEntity<String> handleDuplicateInventoryItem(
            DuplicateInventoryItemException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InvalidStockOperationException.class)
    public ResponseEntity<String> handleInvalidStockOperation(
            InvalidStockOperationException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<String> handleOptimisticLockingFailure(
            ObjectOptimisticLockingFailureException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body("The record was modified by another request. Please reload and try again.");
    }

    @ExceptionHandler(DuplicateActivePharmacyStaffMembershipException.class)
    public ResponseEntity<String> handleDuplicateActivePharmacyStaffMembership(
            DuplicateActivePharmacyStaffMembershipException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PharmacyStaffMembershipNotFoundException.class)
    public ResponseEntity<String> handlePharmacyStaffMembershipNotFound(
            PharmacyStaffMembershipNotFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PharmacyNotActiveException.class)
    public ResponseEntity<String> handlePharmacyNotActive(
            PharmacyNotActiveException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PharmacyStaffMembershipNotActiveException.class)
    public ResponseEntity<String> handlePharmacyStaffMembershipNotActive(
            PharmacyStaffMembershipNotActiveException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PrescriptionSubmissionNotFoundException.class)
    public ResponseEntity<String> handlePrescriptionSubmissionNotFound(
            PrescriptionSubmissionNotFoundException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PrescriptionNotSubmittableException.class)
    public ResponseEntity<String> handlePrescriptionNotSubmittable(
            PrescriptionNotSubmittableException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(ActiveSubmissionAlreadyExistsException.class)
    public ResponseEntity<String> handleActiveSubmissionAlreadyExists(
            ActiveSubmissionAlreadyExistsException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(InvalidSubmissionTransitionException.class)
    public ResponseEntity<String> handleInvalidSubmissionTransition(
            InvalidSubmissionTransitionException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(exception.getMessage());
    }

    @ExceptionHandler(PharmacyStaffAccessDeniedException.class)
    public ResponseEntity<String> handlePharmacyStaffAccessDenied(
            PharmacyStaffAccessDeniedException exception) {

        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(exception.getMessage());
    }
}