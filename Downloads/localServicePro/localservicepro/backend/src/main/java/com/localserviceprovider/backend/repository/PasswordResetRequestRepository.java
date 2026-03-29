package com.localserviceprovider.backend.repository;

import com.localserviceprovider.backend.model.PasswordResetRequest;
import com.localserviceprovider.backend.model.PasswordResetRequestStatus;
import com.localserviceprovider.backend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PasswordResetRequestRepository extends JpaRepository<PasswordResetRequest, Long> {
    List<PasswordResetRequest> findAllByOrderByRequestedAtDesc();

    List<PasswordResetRequest> findByStatusOrderByRequestedAtDesc(PasswordResetRequestStatus status);

    Optional<PasswordResetRequest> findFirstByUserAndStatusOrderByRequestedAtDesc(User user, PasswordResetRequestStatus status);
}
