package com.coderaah.medtrack.pharmacy.exception;

public class PharmacyStaffAccessDeniedException extends RuntimeException {

    public PharmacyStaffAccessDeniedException(String message) {
        super(message);
    }
}