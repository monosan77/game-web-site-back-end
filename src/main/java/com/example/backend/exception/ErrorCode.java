package com.example.backend.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    INVALID_INPUT(HttpStatus.BAD_REQUEST, "入力値が不正です"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "対象が見つかりません"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "認証が必要です"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "権限がありません"),
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT, "このメールアドレスは既に登録されています"),
    ALREADY_EXISTS(HttpStatus.CONFLICT, "既に登録されています"),
    // 深淵の墓標: 遺品がほかの人に先に拾われていた・進み具合がほかの PC で先に保存されていた
    GRAVE_TAKEN(HttpStatus.CONFLICT, "遺品はもう拾われている"),
    SAVE_CONFLICT(HttpStatus.CONFLICT, "ほかの場所で新しく保存されています"),
    TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "試行回数が多すぎます。しばらくしてからもう一度お試しください"),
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
