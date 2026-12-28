package edu.team13.helpdesk.common.web;

import edu.team13.helpdesk.ticket.application.NotFoundException;
import edu.team13.helpdesk.ticket.domain.NotAllowedException;
import edu.team13.helpdesk.ticket.domain.TicketRuleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.util.Arrays;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail invalidInput(IllegalArgumentException e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid input", e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail unreadableBody(HttpMessageNotReadableException e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid input", unreadableBodyDetail(e));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail wrongParameterType(MethodArgumentTypeMismatchException e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid input", wrongValueDetail(e.getName(), e.getRequiredType()));
    }

    @ExceptionHandler(NotAllowedException.class)
    public ProblemDetail notAllowed(NotAllowedException e) {
        return problem(HttpStatus.FORBIDDEN, "Not allowed", e.getMessage());
    }

    @ExceptionHandler(TicketRuleException.class)
    public ProblemDetail ruleViolation(TicketRuleException e) {
        return problem(HttpStatus.CONFLICT, "Rule violation", e.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail notFound(NotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Not found", e.getMessage());
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ProblemDetail concurrentChange(ObjectOptimisticLockingFailureException e) {
        return problem(HttpStatus.CONFLICT, "Concurrent change", "the ticket was changed by someone else, reload and try again");
    }

    private static String unreadableBodyDetail(HttpMessageNotReadableException e) {
        if (e.getMostSpecificCause() instanceof MismatchedInputException invalid) {
            if (invalid.getPath().isEmpty()) {
                return "request body must be a JSON object";
            }
            String field = invalid.getPath().getLast().getPropertyName();
            return wrongValueDetail(field, invalid.getTargetType());
        }
        return "request body is not valid JSON";
    }

    private static String wrongValueDetail(String name, Class<?> type) {
        if (type == null || !type.isEnum()) {
            return name + " has an invalid value";
        }
        String allowed = Arrays.stream(type.getEnumConstants())
                .map(Object::toString)
                .collect(Collectors.joining(", "));
        return name + " must be one of: " + allowed;
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        log.info("{} {}: {}", status.value(), title, detail);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
