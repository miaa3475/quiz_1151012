package com.example.dynamic_durvey.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import com.example.dynamic_durvey.dto.ApiResponse;
/**
* 1. @RestControllerAdvice 結合 @ControllerAdvice 與 @ResponseBody，定義全域 REST
* 例外處理策略。 2. @ExceptionHandler 精確度由上而下匹配，具體例外需放在泛用例外之前。 3. 補強：新增
* UnauthorizedException (401)、ConflictException (409)，並為
* MethodArgumentNotValidException 加上 FieldError 判空。
*/
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<?> denied() {
        return ResponseEntity.status(403).body(ApiResponse.failure("沒有此問卷的管理權限"));
    }
	// 401 未授權例外：缺少 Bearer Token、格式錯誤或 JWT 驗證失敗
	@SuppressWarnings("serial")
	public static class UnauthorizedException extends RuntimeException {
		public UnauthorizedException(String message) {
			super(message);
		}
	}
	// 409 衝突例外：帳號/Email 重複或重複填寫問卷
	@SuppressWarnings("serial")
	public static class ConflictException extends RuntimeException {
		public ConflictException(String message) {
			super(message);
		}
	}
	// 1. 攔截 JSON 格式錯誤、Enum 不合法或型態轉換失敗（400）
	@SuppressWarnings("rawtypes")
	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiResponse> handleHttpMessageNotReadable(HttpMessageNotReadableException e) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.failure("請求的 JSON 格式錯誤或資料型態不符"));
	}
	// 1-1. 攔截 PathVariable / RequestParam 型態轉換失敗（400）
	@SuppressWarnings("rawtypes")
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ApiResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
		String fieldName = e.getName();
		return ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body(ApiResponse.failure("參數 [" + fieldName + "] 的資料格式不正確"));
	}
	// 2. 攔截身分驗證失敗（401）
	@SuppressWarnings("rawtypes")
	@ExceptionHandler(UnauthorizedException.class)
	public ResponseEntity<ApiResponse> handleUnauthorized(UnauthorizedException e) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.failure(e.getMessage()));
	}
	// 3. 攔截資料衝突（409）
	@SuppressWarnings("rawtypes")
	@ExceptionHandler(ConflictException.class)
	public ResponseEntity<ApiResponse> handleConflict(ConflictException e) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.failure(e.getMessage()));
	}
    // 5. 攔截 @Valid 驗證失敗（400）；先判空避免無 FieldError 時自爆 NullPointerException
	@SuppressWarnings("rawtypes")
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiResponse> handleValidationException(MethodArgumentNotValidException e) {
		FieldError fieldError = e.getBindingResult().getFieldError();
		String message;
		if (fieldError != null && fieldError.getDefaultMessage() != null) {
			message = fieldError.getDefaultMessage();
		} else if (!e.getBindingResult().getAllErrors().isEmpty()) {
			message = e.getBindingResult().getAllErrors().get(0).getDefaultMessage();
		} else {
			message = "請求參數驗證失敗";
		}
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.failure(message));
	}
	// 6. 攔截其他未預期系統例外（500）
	@SuppressWarnings("rawtypes")
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse> handleGeneralException(Exception e) {
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(ApiResponse.failure("系統發生錯誤，請稍後再試"));
	}
}

