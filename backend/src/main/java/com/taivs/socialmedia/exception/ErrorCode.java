package com.taivs.socialmedia.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;

import lombok.Getter;

@Getter
public enum ErrorCode {
    UNCATEGORIZED_EXCEPTION(9999, "Uncategorized error", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_KEY(1001, "Invalid request data", HttpStatus.BAD_REQUEST),
    USER_EXISTED(1002, "User existed", HttpStatus.BAD_REQUEST),
    USERNAME_INVALID(1003, "Username must be at least {min} characters", HttpStatus.BAD_REQUEST),
    INVALID_PASSWORD(1004, "Password must be at least {min} characters", HttpStatus.BAD_REQUEST),
    USER_NOT_EXISTED(1005, "User not existed", HttpStatus.NOT_FOUND),
    UNAUTHENTICATED(1006, "Unauthenticated", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED(1007, "You do not have permission", HttpStatus.FORBIDDEN),
    INVALID_DOB(1008, "Your age must be at least {min}", HttpStatus.BAD_REQUEST),
    FIRSTNAME_INVALID(1009, "First name is invalid", HttpStatus.BAD_REQUEST),
    LASTNAME_INVALID(1010, "Last name is invalid", HttpStatus.BAD_REQUEST),
    INVALID_REQUEST(1011, "Invalid request", HttpStatus.BAD_REQUEST),
    WRONG_PASSWORD(1012, "Wrong password", HttpStatus.BAD_REQUEST),
    OAUTH2_USER_NO_PASSWORD(1013, "This account is registered by Google. Please set a password first to login with username/password", HttpStatus.BAD_REQUEST),
    INVALID_TOKEN(1014, "Invalid or expired token", HttpStatus.BAD_REQUEST),
    TOKEN_EXPIRED(1015, "Token has expired", HttpStatus.BAD_REQUEST),
    EMAIL_ALREADY_VERIFIED(1016, "Email already verified", HttpStatus.BAD_REQUEST),
    EMAIL_INVALID(1017, "Email is invalid", HttpStatus.BAD_REQUEST),
    PASSWORD_INVALID(1018, "Password must be at least 8 characters", HttpStatus.BAD_REQUEST),
    EMAIL_NOT_VERIFIED(1019, "Email not verified. Please check your email and verify your account", HttpStatus.FORBIDDEN),
    EMAIL_SEND_FAILED(1020, "Failed to send email. Please try again later", HttpStatus.INTERNAL_SERVER_ERROR),
    EMAIL_EXISTED(1021, "Email already exists", HttpStatus.BAD_REQUEST),
    MAX_RESEND_ATTEMPTS_REACHED(1022, "Maximum resend attempts reached. Please contact support", HttpStatus.TOO_MANY_REQUESTS),
    EMAIL_REGISTERED_VIA_OAUTH2(1023, "This email is already registered via OAuth2. Please login with your OAuth2 provider or set a password to use username/password login", HttpStatus.BAD_REQUEST),
    PASSWORD_ALREADY_SET(1024, "Password is already set for this account", HttpStatus.BAD_REQUEST),
    USER_NOT_ACTIVE(1025,"User is not active", HttpStatus.BAD_REQUEST),
    POST_NOT_FOUND(1026,"Post not found",HttpStatus.BAD_REQUEST),
    COMMENT_NOT_FOUND(1027,"Comment not found",HttpStatus.BAD_REQUEST),
    COMMENT_NOT_OWNED(1028,"Comment not owned",HttpStatus.FORBIDDEN),
    FILE_NOT_FOUND(1029,"File not found",HttpStatus.BAD_REQUEST),
    GROUP_NOT_FOUND(1030,"Group not found",HttpStatus.BAD_REQUEST),
    POST_NOT_OWNED(1031,"Post not owned",HttpStatus.FORBIDDEN),
    USER_NOT_JOIN_GROUP(1032, "User not join group",HttpStatus.FORBIDDEN),
    FILE_NOT_OWNED(1033, "File not owned", HttpStatus.FORBIDDEN),
    CANNOT_SHARE_NON_PUBLIC_POST(1034, "Can only share PUBLIC posts", HttpStatus.BAD_REQUEST),
    CANNOT_SHARE_UNPUBLISHED_POST(1035, "Can only share published posts", HttpStatus.BAD_REQUEST),
    INVALID_VISIBILITY_FOR_GROUP(1036, "Invalid visibility for group type", HttpStatus.BAD_REQUEST),
    OAUTH2_TOKEN_EXCHANGE_FAILED(1037, "Failed to exchange OAuth2 authorization code", HttpStatus.BAD_REQUEST),
    OAUTH2_USER_INFO_FAILED(1038, "Failed to retrieve user info from OAuth2 provider", HttpStatus.BAD_REQUEST),
    OAUTH2_AUTHENTICATION_FAILED(1039, "OAuth2 authentication failed", HttpStatus.BAD_REQUEST),
    PHONE_EXISTED(1040,"Phone number existed", HttpStatus.BAD_REQUEST),
    STORY_NOT_FOUND(1041, "Story not found", HttpStatus.NOT_FOUND)
    ;



    ErrorCode(int code, String message, HttpStatusCode statusCode) {
        this.code = code;
        this.message = message;
        this.statusCode = statusCode;
    }

    private final int code;
    private final String message;
    private final HttpStatusCode statusCode;
}

