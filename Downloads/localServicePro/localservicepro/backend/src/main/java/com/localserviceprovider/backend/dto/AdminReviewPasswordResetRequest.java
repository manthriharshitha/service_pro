package com.localserviceprovider.backend.dto;

public class AdminReviewPasswordResetRequest {
    private String newPassword;
    private String reason;

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
