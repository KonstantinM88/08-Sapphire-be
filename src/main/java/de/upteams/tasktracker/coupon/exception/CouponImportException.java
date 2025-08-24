package de.upteams.tasktracker.coupon.exception;

import de.upteams.tasktracker.exception.handling.exceptions.common.RestApiException;
import org.springframework.http.HttpStatus;


public class CouponImportException extends RestApiException {

    public CouponImportException(HttpStatus status, String message) {
        super(status, message);
    }
}

