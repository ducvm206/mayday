package com.ducvm.mayday.exception;

import com.ducvm.mayday.enums.ResponseCode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.math.BigInteger;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		ResponseCode code = ResponseCode.PARAMETER_TYPE_INVALID;
		Object value = ex.getValue();
		if (value != null && value.toString().matches("-?\\d+")) {
			try {
				new BigInteger(value.toString()).longValueExact();
			} catch (ArithmeticException overflow) {
				code = ResponseCode.PARAMETER_VALUE_INVALID;
			}
		}
		return respond(HttpStatus.BAD_REQUEST, code, code.getMessageVi(), Map.of());
	}

	private ResponseEntity<Map<String, Object>> respond(
			HttpStatus status,
			ResponseCode code,
			String message,
			Object data
	) {
		Map<String, Object> body = new LinkedHashMap<>();
		body.put("code", String.valueOf(code.getCode()));
		body.put("message", message);
		body.put("data", data);

		return ResponseEntity.status(status).body(body);
	}

	/**
	 * Handles malformed JSON and JSON fields with incompatible types.
	 */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<Map<String, Object>> handleUnreadableBody(
			HttpMessageNotReadableException ex
	) {
		ResponseCode code = ResponseCode.PARAMETER_TYPE_INVALID;

		return respond(
				HttpStatus.BAD_REQUEST,
				code,
				code.getMessageVi(),
				Map.of()
		);
	}

	/**
	 * Handles unsupported Content-Type.
	 */
	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<Map<String, Object>> handleUnsupportedMediaType(
			HttpMediaTypeNotSupportedException ex
	) {
		ResponseCode code = ResponseCode.PARAMETER_TYPE_INVALID;

		return respond(
				HttpStatus.UNSUPPORTED_MEDIA_TYPE,
				code,
				code.getMessageVi(),
				Map.of()
		);
	}
}
