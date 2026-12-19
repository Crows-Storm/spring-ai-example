package com.crow.example.common.decorator;

import lombok.Getter;

import java.io.Serial;

@Getter
public class BizException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final String code;
    private final String detail;

    public BizException(String message) {
        super(message);
        this.code = null;
        this.detail = null;
    }

    public BizException(String message, Throwable cause) {
        super(message, cause);
        this.code = null;
        this.detail = null;
    }

    public BizException(String message, String detail) {
        super(detail == null || detail.isBlank() ? message : message + ": " + detail);
        this.code = null;
        this.detail = detail;
    }

    public BizException(String code, String message, String detail) {
        super(detail == null || detail.isBlank() ? message : message + ": " + detail);
        this.code = code;
        this.detail = detail;
    }

    public BizException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.detail = null;
    }

    public String getCode() {
        return code;
    }

    public String getDetail() {
        return detail;
    }
}
