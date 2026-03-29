package com.localserviceprovider.backend.dto;

import com.localserviceprovider.backend.model.PasswordResetRequestStatus;

import java.time.LocalDateTime;

public class AdminPasswordResetRequestResponse {
    private Long id;
    private Long userId;
    private String userName;
    private String userEmail;
    private String reason;
    private PasswordResetRequestStatus status;
    private LocalDateTime requestedAt;
    private LocalDateTime reviewedAt;
    private String reviewedByAdminName;

    public AdminPasswordResetRequestResponse(Long id,
                                             Long userId,
                                             String userName,
                                             String userEmail,
                                             String reason,
                                             PasswordResetRequestStatus status,
                                             LocalDateTime requestedAt,
                                             LocalDateTime reviewedAt,
                                             String reviewedByAdminName) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.userEmail = userEmail;
        this.reason = reason;
        this.status = status;
        this.requestedAt = requestedAt;
        this.reviewedAt = reviewedAt;
        this.reviewedByAdminName = reviewedByAdminName;
    }

    public Long getId() {
        return id;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public String getReason() {
        return reason;
    }

    public PasswordResetRequestStatus getStatus() {
        return status;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public String getReviewedByAdminName() {
        return reviewedByAdminName;
    }
}
