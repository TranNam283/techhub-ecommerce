package vn.techhub.catalog.api;

import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import java.util.List;

@RestControllerAdvice
@Order(-1)
public class CatalogErrors {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalidBody(MethodArgumentNotValidException error) {
        return invalidFields(error.getBindingResult().getFieldErrors());
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail invalidArguments(HandlerMethodValidationException error) {
        List<FieldError> fields = error.getBeanResults().stream()
                .flatMap(result -> result.getFieldErrors().stream()).toList();
        return fields.isEmpty() ? error.getBody() : invalidFields(fields);
    }

    private ProblemDetail invalidFields(List<FieldError> fields) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Dữ liệu gửi lên không hợp lệ.");
        problem.setProperty("errors", fields.stream()
                .map(field -> new InvalidField(field.getField(), field.getDefaultMessage())).toList());
        return problem;
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ProblemDetail duplicateKey() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Slug hoặc SKU đã tồn tại.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail invalidReference() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Danh mục, thương hiệu hoặc dữ liệu tham chiếu không hợp lệ.");
    }

    @ExceptionHandler({CannotGetJdbcConnectionException.class, CannotCreateTransactionException.class})
    public ProblemDetail unavailableDatabase() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Chưa kết nối được database Catalog.");
    }

    private record InvalidField(String field, String message) {
    }
}
