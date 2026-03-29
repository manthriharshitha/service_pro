package com.localserviceprovider.backend.dto;

public class PasswordResetRequestCreateRequest {
    private String email;
    private String reason;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
