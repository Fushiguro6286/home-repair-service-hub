package edu.sst.homerepairservicehub.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 409: another customer profile already uses this contact email. */
public class DuplicateEmailException extends ResponseStatusException {

    public DuplicateEmailException(String email) {
        super(HttpStatus.CONFLICT, "A customer profile with email " + email + " already exists");
    }
}
