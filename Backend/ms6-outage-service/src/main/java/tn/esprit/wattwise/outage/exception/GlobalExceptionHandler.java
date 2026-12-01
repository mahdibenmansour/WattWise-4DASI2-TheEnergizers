package tn.esprit.wattwise.outage.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Catches exceptions thrown anywhere in the controllers and turns them into
 * a standard error body (ProblemDetail, RFC 9457):
 * { "type", "title", "status", "detail", "instance", ... }
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** 404: the id does not exist. */
    @ExceptionHandler(OutageReportNotFoundException.class)
    public ProblemDetail handleNotFound(OutageReportNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Outage report not found");
        return problem;
    }

    /** 409: the power was already marked as restored. */
    @ExceptionHandler(OutageAlreadyRestoredException.class)
    public ProblemDetail handleAlreadyRestored(OutageAlreadyRestoredException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Outage already restored");
        return problem;
    }

    /** 400: a @Valid rule failed. We list each wrong field with its message. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Some fields are invalid");
        problem.setTitle("Validation failed");
        problem.setProperty("errors", errors);
        return problem;
    }

    /** 400: the JSON is malformed or a value has the wrong type (e.g. a bad date). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadable(HttpMessageNotReadableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request body is missing or not valid JSON");
        problem.setTitle("Malformed request");
        return problem;
    }

    /** 400: a URL parameter has the wrong type, e.g. ?householdId=abc. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Parameter '" + ex.getName() + "' has an invalid value: " + ex.getValue());
        problem.setTitle("Invalid parameter");
        return problem;
    }
}
