package com.pagtuon.common.dto;

/** The body of every error response: a stable code for the app and a message for the person. */
public record ApiError(String code, String message) {
}
