package com.example.agroclima.core.result

enum class ApiErrorKind {
    VALIDATION,
    INVALID_CREDENTIALS,
    SESSION_EXPIRED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    PAYLOAD_TOO_LARGE,
    BUSINESS_RULE,
    RATE_LIMITED,
    SERVER,
    UNKNOWN
}
