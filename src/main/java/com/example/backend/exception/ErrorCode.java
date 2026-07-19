package com.example.backend.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    INVALID_INPUT(HttpStatus.BAD_REQUEST, "入力値が不正です"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "対象が見つかりません"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "認証が必要です"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "権限がありません"),
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "このメールアドレスは既に登録されています"),
    ALREADY_EXISTS(HttpStatus.CONFLICT, "既に登録されています"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "サーバー内部でエラーが発生しました");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
