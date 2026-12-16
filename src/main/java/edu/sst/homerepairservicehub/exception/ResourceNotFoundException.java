package edu.sst.homerepairservicehub.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** 404: a record (or the owner a request refers to) does not exist. */
public class ResourceNotFoundException extends ResponseStatusException {

    public ResourceNotFoundException(String resource, Long id) {
        super(HttpStatus.NOT_FOUND, resource + " not found with id " + id);
    }
}
