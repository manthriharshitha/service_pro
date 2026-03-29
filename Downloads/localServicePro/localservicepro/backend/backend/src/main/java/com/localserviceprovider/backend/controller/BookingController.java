package com.localserviceprovider.backend.controller;

import com.localserviceprovider.backend.dto.BookingRequest;
import com.localserviceprovider.backend.dto.UserBookingResponse;
import com.localserviceprovider.backend.model.Booking;
import com.localserviceprovider.backend.model.BookingStatus;
import com.localserviceprovider.backend.model.PaymentStatus;
import com.localserviceprovider.backend.model.Service;
import com.localserviceprovider.backend.model.User;
import com.localserviceprovider.backend.repository.BookingRepository;
import com.localserviceprovider.backend.repository.ServiceRepository;
import com.localserviceprovider.backend.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@RestController
@RequestMapping("/bookings")
public class BookingController {

    private final BookingRepository bookingRepository;
    private final ServiceRepository serviceRepository;
    private final UserRepository userRepository;
    private final ConcurrentMap<String, Object> bookingLocks = new ConcurrentHashMap<>();

    public BookingController(BookingRepository bookingRepository,
                             ServiceRepository serviceRepository,
                             UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.serviceRepository = serviceRepository;
        this.userRepository = userRepository;
    }

    @PostMapping
    @PreAuthorize("hasRole('USER')")
        public ResponseEntity<?> createBooking(@RequestBody BookingRequest request,
                           @AuthenticationPrincipal User currentUser) {
        Service service = serviceRepository.findById(request.getServiceId())
            .orElseThrow(() -> new RuntimeException("Service not found"));

        User customer = userRepository.findById(currentUser.getId())
            .orElseThrow(() -> new RuntimeException("Customer not found"));

        User provider = service.getProvider();

        LocalDate bookingDate = request.getBookingDate() != null ? request.getBookingDate() : LocalDate.now();
        LocalTime startTime = request.getStartTime();
        LocalTime endTime = request.getEndTime();
        if (startTime == null || endTime == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Start time and end time are required for booking."));
        }

        String lockKey = provider.getId() + "_" + bookingDate;
        Object lock = bookingLocks.computeIfAbsent(lockKey, key -> new Object());

        synchronized (lock) {
            // Strictly prevent overlapping bookings using startTime and endTime only
            List<Booking> providerBookings = bookingRepository.findByProviderAndBookingDateBetween(provider, bookingDate, bookingDate);
            boolean overlapExists = providerBookings.stream()
                    .filter(existing -> existing.getStatus() != BookingStatus.CANCELLED
                            && existing.getStatus() != BookingStatus.REJECTED)
                    .anyMatch(existing -> {
                        if (existing.getStartTime() == null || existing.getEndTime() == null) {
                            return false;
                        }
                        LocalTime existingStart = existing.getStartTime();
                        LocalTime existingEnd = existing.getEndTime();
                        // Check if new booking overlaps with existing booking
                        return startTime.isBefore(existingEnd) && endTime.isAfter(existingStart);
                    });
            if (overlapExists) {
                return ResponseEntity.badRequest().body(Map.of("error", "This slot overlaps with an existing booking."));
            }

            Booking booking = new Booking();
            booking.setService(service);
            booking.setCustomer(customer);
            booking.setProvider(provider);
            booking.setStatus(BookingStatus.PENDING);
            booking.setPaymentStatus(PaymentStatus.PAID);
            booking.setBookingDate(bookingDate);
            booking.setStartTime(startTime);
            booking.setEndTime(endTime);
            booking.setBookingTime(startTime); // for legacy compatibility
            booking.setAddress(request.getAddress() == null || request.getAddress().isBlank() ? "Address not provided" : request.getAddress());
            bookingRepository.save(booking);

            return ResponseEntity.ok(Map.of("message", "Booking created", "bookingId", booking.getId()));
        }
        }

    @GetMapping("/me")
    @PreAuthorize("hasRole('USER')")
    public List<UserBookingResponse> myBookings(@AuthenticationPrincipal User currentUser) {
        User customer = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new RuntimeException("Customer not found"));
        return bookingRepository.findByCustomer(customer)
                .stream()
                .map(booking -> new UserBookingResponse(
                        booking.getId(),
                        booking.getService().getTitle(),
                        booking.getProvider().getName(),
                        booking.getBookingDate(),
                        booking.getBookingTime(),
                        booking.getStartTime(),
                        booking.getEndTime(),
                        booking.getAddress(),
                        booking.getStatus(),
                        booking.getCancellationReason()))
                .toList();
    }
}
