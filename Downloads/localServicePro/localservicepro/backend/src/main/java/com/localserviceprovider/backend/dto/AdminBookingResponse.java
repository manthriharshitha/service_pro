package com.localserviceprovider.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.localserviceprovider.backend.model.BookingStatus;
import com.localserviceprovider.backend.model.PaymentStatus;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class AdminBookingResponse {
    private Long id;
    private String serviceTitle;
    private String customerName;
    private String providerName;
    private LocalDate bookingDate;
    private BookingStatus status;
    private PaymentStatus paymentStatus;
    private String address;
    private String bookingTime;
    private LocalTime startTime;
    private LocalTime endTime;
    private String cancellationReason;
    private static final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

    public AdminBookingResponse(Long id,
                                String serviceTitle,
                                String customerName,
                                String providerName,
                                LocalDate bookingDate,
                                BookingStatus status,
                                PaymentStatus paymentStatus,
                                String address,
                                String bookingTime,
                                LocalTime startTime,
                                LocalTime endTime,
                                String cancellationReason) {
        this.id = id;
        this.serviceTitle = serviceTitle;
        this.customerName = customerName;
        this.providerName = providerName;
        this.bookingDate = bookingDate;
        this.status = status;
        this.paymentStatus = paymentStatus;
        this.address = address;
        this.bookingTime = bookingTime;
        this.startTime = startTime;
        this.endTime = endTime;
        this.cancellationReason = cancellationReason;
    }

    public Long getId() {
        return id;
    }

    public String getServiceTitle() {
        return serviceTitle;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getProviderName() {
        return providerName;
    }

    public LocalDate getBookingDate() {
        return bookingDate;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public String getAddress() {
        return address;
    }

    public String getBookingTime() {
        return bookingTime;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    @JsonProperty("timeSlot")
    public String getFormattedTimeSlot() {
        if (startTime != null && endTime != null) {
            return startTime.format(timeFormatter) + " - " + endTime.format(timeFormatter);
        } else if (bookingTime != null && !bookingTime.isEmpty()) {
            return bookingTime;
        }
        return null;
    }
}
