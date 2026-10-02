package dev.sondank.projectbackend.exception;
import dev.sondank.projectbackend.dto.error.ApiErrorResponse;
import dev.sondank.projectbackend.dto.error.FieldViolation;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.server.ResponseStatusException;


import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler  {


   //1. Xu li @Valid khi not valid
   @ExceptionHandler(MethodArgumentNotValidException.class) //xu li cai exception nao
   @ResponseStatus(HttpStatus.BAD_REQUEST) //code, dùng response status vì lúc nào sai validation cũng là bad rquest
   public ApiErrorResponse handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
      List<FieldViolation> violations = ex.getBindingResult().getFieldErrors().stream()
              .map(err -> new FieldViolation(err.getField(), err.getDefaultMessage()))
              .toList();

      return new ApiErrorResponse(
              HttpStatus.BAD_REQUEST.value(),
              "VALIDATION_FAILED",
              "Validation Failed",
              request.getRequestURI(),
              violations);
   }

   //2. Xu li cho ResponseStatus, dung response entity vi code va message con tuy vao truong hop
   @ExceptionHandler(ResponseStatusException.class)
   public ResponseEntity<ApiErrorResponse> handleResponse(ResponseStatusException ex, HttpServletRequest request) {
      String message = ex.getStatusCode().is5xxServerError() ? "An unexpected error occurred" : ex.getReason();

      if (message == null || message.isBlank()) {
         message = "Request could not be processed";
      }


       ApiErrorResponse body = new ApiErrorResponse(
               ex.getStatusCode().value(),
               errorCodeOf(ex.getStatusCode()),
               message,
               request.getRequestURI(),
               List.of() //Chuoi rong vi ko co violation
       );

      return ResponseEntity.status(ex.getStatusCode()).headers(ex.getHeaders()).body(body);
   }

   //3.Xu li Unexpected
   @ExceptionHandler(Exception.class)
   public ResponseEntity<ApiErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
       //log nay truyen vao console, con o ngoai client chi biet loi la 500, khong biet chi tiet loi la gi
       log.error("Unhandled error at {} {}", request.getMethod(), request.getRequestURI(), ex); //phai co exception truyen vao mac du se an chi tiet cua no di

       ApiErrorResponse body = new ApiErrorResponse(
               HttpStatus.INTERNAL_SERVER_ERROR.value(),
               "INTERNAL_ERROR",
               "An unexpected error occurred",
               request.getRequestURI(),
               List.of()
       );

       return ResponseEntity
               .status(HttpStatus.INTERNAL_SERVER_ERROR)
               .body(body);
   }

    private String errorCodeOf(HttpStatusCode statusCode) {
        HttpStatus status = HttpStatus.resolve(statusCode.value());
        return status != null ? status.name() : "HTTP_" + statusCode.value();
    }
}
