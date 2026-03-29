package com.localserviceprovider.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.localserviceprovider.backend.model.BookingStatus;
import com.localserviceprovider.backend.model.PaymentStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class ProviderBookingResponse {
    private Long id;
    private String customerName;
    private String serviceTitle;
    private LocalDate bookingDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String address;
    private BookingStatus status;
    private PaymentStatus paymentStatus;
    private static final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

    public ProviderBookingResponse(Long id, String customerName, String serviceTitle, LocalDate bookingDate, LocalTime startTime, LocalTime endTime, String address, BookingStatus status, PaymentStatus paymentStatus) {
        this.id = id;
        this.customerName = customerName;
        this.serviceTitle = serviceTitle;
        this.bookingDate = bookingDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.address = address;
        this.status = status;
        this.paymentStatus = paymentStatus;
    }

    public Long getId() { return id; }
    public String getCustomerName() { return customerName; }
    public String getServiceTitle() { return serviceTitle; }
    public LocalDate getBookingDate() { return bookingDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getAddress() { return address; }
    public BookingStatus getStatus() { return status; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }

    @JsonProperty("timeSlot")
    public String getFormattedTimeSlot() {
        if (startTime != null && endTime != null) {
            return startTime.format(timeFormatter) + " - " + endTime.format(timeFormatter);
        }
        return null;
    }
}