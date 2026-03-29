package com.localserviceprovider.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.localserviceprovider.backend.model.BookingStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class UserBookingResponse {
    private Long id;
    private String serviceTitle;
    private String providerName;
    private LocalDate bookingDate;
    private LocalTime bookingTime;
    private LocalTime startTime;
    private LocalTime endTime;
    private String address;
    private BookingStatus status;
    private String cancellationReason;
    private static final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

    public UserBookingResponse(Long id,
                               String serviceTitle,
                               String providerName,
                               LocalDate bookingDate,
                               LocalTime bookingTime,
                               LocalTime startTime,
                               LocalTime endTime,
                               String address,
                               BookingStatus status,
                               String cancellationReason) {
        this.id = id;
        this.serviceTitle = serviceTitle;
        this.providerName = providerName;
        this.bookingDate = bookingDate;
        this.bookingTime = bookingTime;
        this.startTime = startTime;
        this.endTime = endTime;
        this.address = address;
        this.status = status;
        this.cancellationReason = cancellationReason;
    }

    public Long getId() {
        return id;
    }

    public String getServiceTitle() {
        return serviceTitle;
    }

    public String getProviderName() {
        return providerName;
    }

    public LocalDate getBookingDate() {
        return bookingDate;
    }

    public LocalTime getBookingTime() {
        return bookingTime;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getAddress() {
        return address;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    @JsonProperty("timeSlot")
    public String getFormattedTimeSlot() {
        if (startTime != null && endTime != null) {
            return startTime.format(timeFormatter) + " - " + endTime.format(timeFormatter);
        } else if (bookingTime != null) {
            // For legacy bookings, show just the hour and minute
            return bookingTime.format(timeFormatter);
        }
        return null;
    }
}
