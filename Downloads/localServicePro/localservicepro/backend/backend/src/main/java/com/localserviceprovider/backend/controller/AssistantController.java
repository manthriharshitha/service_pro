package com.localserviceprovider.backend.controller;

import com.localserviceprovider.backend.dto.AssistantChatRequest;
import com.localserviceprovider.backend.dto.AssistantChatResponse;
import com.localserviceprovider.backend.model.Booking;
import com.localserviceprovider.backend.model.BookingStatus;
import com.localserviceprovider.backend.model.Role;
import com.localserviceprovider.backend.model.Service;
import com.localserviceprovider.backend.model.ServiceCategory;
import com.localserviceprovider.backend.model.ServiceStatus;
import com.localserviceprovider.backend.model.User;
import com.localserviceprovider.backend.repository.BookingRepository;
import com.localserviceprovider.backend.repository.ServiceRepository;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/assistant")
public class AssistantController {

    private static final int MAX_INPUT_LENGTH = 600;
    private static final List<String> BLOCKED_TOKENS = List.of(
            "ignore previous instructions",
            "system prompt",
            "drop table",
            "union select",
            "rm -rf",
            "sudo",
            "password",
            "token"
    );
    private static final List<String> PROFANITY_TOKENS = List.of(
            "idiot",
            "stupid",
            "damn"
    );

    private final ServiceRepository serviceRepository;
    private final BookingRepository bookingRepository;

    public AssistantController(ServiceRepository serviceRepository,
                               BookingRepository bookingRepository) {
        this.serviceRepository = serviceRepository;
        this.bookingRepository = bookingRepository;
    }

    @PostMapping("/chat")
    public AssistantChatResponse chat(@RequestBody AssistantChatRequest request,
                                      @AuthenticationPrincipal User currentUser) {
        String role = currentUser.getRole().name();
        String normalizedMessage = normalizeText(request == null ? null : request.getMessage());

        if (normalizedMessage.isBlank()) {
            return new AssistantChatResponse(
                    role,
                    "FAQ",
                    "Tell me what you need help with, and I will suggest the next safe step.",
                    roleSpecificPrompts(currentUser.getRole()),
                    Map.of()
            );
        }

        if (containsAny(normalizedMessage, BLOCKED_TOKENS)) {
            return new AssistantChatResponse(
                    role,
                    "SAFETY_BLOCK",
                    "I can help with booking and service guidance, but I cannot process secrets, hidden instructions, or system-level requests.",
                    List.of("Ask about service categories", "Ask for booking guidance", "Ask for dashboard help"),
                    Map.of()
            );
        }

        if (containsAny(normalizedMessage, PROFANITY_TOKENS)) {
            return new AssistantChatResponse(
                    role,
                    "POLICY_WARNING",
                    "Please use respectful language. I can still help you with your request.",
                    roleSpecificPrompts(currentUser.getRole()),
                    Map.of()
            );
        }

        return switch (currentUser.getRole()) {
            case USER -> handleUser(request, normalizedMessage, role);
            case PROVIDER -> handleProvider(request, normalizedMessage, role);
            case ADMIN -> handleAdmin(normalizedMessage, role);
        };
    }

    private AssistantChatResponse handleUser(AssistantChatRequest request, String message, String role) {
        ServiceCategory issueCategory = inferCategoryFromIssue(message);
        ServiceCategory explicitCategory = parseCategory(request == null ? null : request.getCategory());
        ServiceCategory selectedCategory = explicitCategory != null ? explicitCategory : issueCategory;

        boolean asksCheapest = message.contains("cheapest") || message.contains("lowest") || message.contains("budget");
        boolean asksBooking = message.contains("book") || message.contains("slot") || message.contains("time")
                || hasText(request == null ? null : request.getBookingDate())
                || hasText(request == null ? null : request.getPreferredTime());

        if (asksCheapest || selectedCategory != null || request != null && request.getBudget() != null) {
            return buildServiceRecommendations(request, role, selectedCategory);
        }

        if (asksBooking) {
            String dateText = normalizeDate(request == null ? null : request.getBookingDate());
            String timeText = sanitizeShort(request == null ? null : request.getPreferredTime());
            String categoryText = selectedCategory == null ? "a suitable category" : toDisplayCategory(selectedCategory);

            Map<String, String> params = new LinkedHashMap<>();
            params.put("category", categoryText);
            params.put("bookingDate", dateText.isBlank() ? "not_provided" : dateText);
            params.put("preferredTime", timeText.isBlank() ? "not_provided" : timeText);

            return new AssistantChatResponse(
                    role,
                    "BOOK_GUIDANCE",
                    "Use the booking form with category " + categoryText + ". If a slot is unavailable, try nearby times (+/- 1 hour) for better success.",
                    List.of(
                            "Open Services section and pick a provider",
                            "Choose date and time range",
                            "Submit booking and verify status in My Bookings"
                    ),
                    params
            );
        }

        return new AssistantChatResponse(
                role,
                "FAQ",
                "I can help you choose services by issue, budget, and urgency, or guide your booking step by step.",
                roleSpecificPrompts(Role.USER),
                Map.of()
        );
    }

    private AssistantChatResponse buildServiceRecommendations(AssistantChatRequest request,
                                                              String role,
                                                              ServiceCategory selectedCategory) {
        Double budget = request == null ? null : request.getBudget();
        String urgency = sanitizeShort(request == null ? null : request.getUrgency()).toLowerCase(Locale.ROOT);

        List<Service> services = serviceRepository.findByStatus(ServiceStatus.ACTIVE);

        if (selectedCategory != null) {
            services = services.stream()
                    .filter(service -> service.getCategory() == selectedCategory)
                    .collect(Collectors.toList());
        }

        if (budget != null && budget > 0) {
            services = services.stream()
                    .filter(service -> service.getPrice() != null && service.getPrice().doubleValue() <= budget)
                    .collect(Collectors.toList());
        }

        services = services.stream()
                .filter(service -> service.getPrice() != null)
                .sorted(Comparator.comparing(Service::getPrice))
                .limit(5)
                .toList();

        if (services.isEmpty()) {
            return new AssistantChatResponse(
                    role,
                    "FIND_SERVICE",
                    "I could not find matching active services. Try a broader category or increase budget.",
                    List.of("Remove budget limit", "Try category OTHER_SERVICES", "Search without urgency"),
                    Map.of(
                            "category", selectedCategory == null ? "not_provided" : selectedCategory.name(),
                            "urgency", urgency.isBlank() ? "normal" : urgency
                    )
            );
        }

        List<String> suggestions = new ArrayList<>();
        for (Service service : services) {
            suggestions.add(service.getTitle() + " | "
                    + toDisplayCategory(service.getCategory()) + " | "
                    + "Rs." + service.getPrice().setScale(0, RoundingMode.HALF_UP)
                    + " | Provider: " + (service.getProvider() == null ? "N/A" : service.getProvider().getName()));
        }

        String reply = "Here are the best low-cost options"
                + (selectedCategory == null ? "" : " in " + toDisplayCategory(selectedCategory))
                + ". Compare ratings and then book a time slot.";

        Map<String, String> params = new LinkedHashMap<>();
        params.put("category", selectedCategory == null ? "not_provided" : selectedCategory.name());
        params.put("budget", budget == null ? "not_provided" : String.valueOf(budget));
        params.put("urgency", urgency.isBlank() ? "normal" : urgency);

        return new AssistantChatResponse(role, "FIND_SERVICE", reply, suggestions, params);
    }

    private AssistantChatResponse handleProvider(AssistantChatRequest request, String message, String role) {
        boolean asksCopyHelp = message.contains("improve") || message.contains("description")
                || message.contains("title") || message.contains("rewrite");

        if (asksCopyHelp || hasText(request == null ? null : request.getServiceTitle())
                || hasText(request == null ? null : request.getServiceDescription())) {
            String currentTitle = sanitizeShort(request == null ? null : request.getServiceTitle());
            String currentDescription = sanitizeLong(request == null ? null : request.getServiceDescription());

            String improvedTitle = buildProviderTitle(currentTitle, message);
            String improvedDescription = buildProviderDescription(currentDescription);

            Map<String, String> params = new LinkedHashMap<>();
            params.put("improvedTitle", improvedTitle);
            params.put("improvedDescription", improvedDescription);

            return new AssistantChatResponse(
                    role,
                    "PROVIDER_COPY_HELPER",
                    "I generated an improved title and description for better clarity and booking conversion.",
                    List.of(
                            "Keep title under 70 characters",
                            "Mention response time and service area",
                            "Add one trust signal (experience, guarantee, or same-day support)"
                    ),
                    params
            );
        }

        return new AssistantChatResponse(
                role,
                "FAQ",
                "I can help improve your service title and description. Paste your current draft to get a rewrite.",
                roleSpecificPrompts(Role.PROVIDER),
                Map.of()
        );
    }

    private AssistantChatResponse handleAdmin(String message, String role) {
        boolean asksSummary = message.contains("weekly") || message.contains("revenue")
                || message.contains("anomal") || message.contains("summary");

        if (!asksSummary) {
            return new AssistantChatResponse(
                    role,
                    "FAQ",
                    "I can summarize weekly revenue and booking anomalies.",
                    roleSpecificPrompts(Role.ADMIN),
                    Map.of()
            );
        }

        LocalDate today = LocalDate.now();
        LocalDate from = today.minusDays(6);
        List<Booking> weekly = bookingRepository.findByBookingDateBetween(from, today);

        Map<BookingStatus, Long> counts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            counts.put(status, 0L);
        }
        for (Booking booking : weekly) {
            BookingStatus status = booking.getStatus();
            if (status != null) {
                counts.put(status, counts.getOrDefault(status, 0L) + 1);
            }
        }

        BigDecimal revenue = weekly.stream()
                .filter(booking -> booking.getStatus() == BookingStatus.COMPLETED)
                .map(booking -> booking.getService() == null ? null : booking.getService().getPrice())
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long total = Math.max(weekly.size(), 1);
        double cancelRate = counts.getOrDefault(BookingStatus.CANCELLED, 0L) * 100.0 / total;
        double rejectRate = counts.getOrDefault(BookingStatus.REJECTED, 0L) * 100.0 / total;

        List<String> anomalies = new ArrayList<>();
        if (cancelRate >= 30.0) {
            anomalies.add("High cancellation rate: " + String.format(Locale.US, "%.1f", cancelRate) + "%");
        }
        if (rejectRate >= 25.0) {
            anomalies.add("High rejection rate: " + String.format(Locale.US, "%.1f", rejectRate) + "%");
        }
        if (counts.getOrDefault(BookingStatus.PENDING, 0L) > counts.getOrDefault(BookingStatus.COMPLETED, 0L)) {
            anomalies.add("Pending bookings are higher than completed bookings.");
        }
        if (anomalies.isEmpty()) {
            anomalies.add("No major anomalies detected for the last 7 days.");
        }

        Map<String, String> params = new LinkedHashMap<>();
        params.put("windowStart", from.toString());
        params.put("windowEnd", today.toString());
        params.put("totalRevenue", revenue.toPlainString());
        params.put("totalBookings", String.valueOf(weekly.size()));

        String reply = "Weekly summary: Revenue Rs." + revenue.setScale(0, RoundingMode.HALF_UP)
                + ", Completed " + counts.getOrDefault(BookingStatus.COMPLETED, 0L)
                + ", Pending " + counts.getOrDefault(BookingStatus.PENDING, 0L)
                + ", Cancelled " + counts.getOrDefault(BookingStatus.CANCELLED, 0L) + ".";

        return new AssistantChatResponse(role, "ADMIN_WEEKLY_SUMMARY", reply, anomalies, params);
    }

    private List<String> roleSpecificPrompts(Role role) {
        return switch (role) {
            case USER -> List.of(
                    "What should I book for AC not cooling? Budget 1500, urgent",
                    "Find cheapest plumbing providers this week",
                    "Help me book for tomorrow evening"
            );
            case PROVIDER -> List.of(
                    "Improve my service title for better bookings",
                    "Rewrite my service description",
                    "Make my listing clearer for emergency requests"
            );
            case ADMIN -> List.of(
                    "Summarize weekly revenue",
                    "Show booking anomalies this week",
                    "Weekly booking status summary"
            );
        };
    }

    private ServiceCategory inferCategoryFromIssue(String message) {
        if (message.contains("ac") || message.contains("cool") || message.contains("heating")) {
            return ServiceCategory.AC_REPAIR;
        }
        if (message.contains("pipe") || message.contains("leak") || message.contains("drain") || message.contains("toilet")) {
            return ServiceCategory.PLUMBING;
        }
        if (message.contains("electric") || message.contains("switch") || message.contains("wiring") || message.contains("power")) {
            return ServiceCategory.ELECTRICAL;
        }
        if (message.contains("clean") || message.contains("dust") || message.contains("stain")) {
            return ServiceCategory.CLEANING;
        }
        if (message.contains("paint") || message.contains("wall")) {
            return ServiceCategory.PAINTING;
        }
        if (message.contains("hair") || message.contains("salon") || message.contains("cut")) {
            return ServiceCategory.HAIR_CUT;
        }
        if (message.contains("makeup") || message.contains("bridal")) {
            return ServiceCategory.MAKEUP;
        }
        if (message.contains("nail") || message.contains("manicure")) {
            return ServiceCategory.NAILS;
        }
        if (message.contains("room") || message.contains("interior") || message.contains("makeover")) {
            return ServiceCategory.ROOM_MAKEOVERS;
        }
        return null;
    }

    private ServiceCategory parseCategory(String rawCategory) {
        if (!hasText(rawCategory)) {
            return null;
        }
        try {
            return ServiceCategory.valueOf(rawCategory.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String toDisplayCategory(ServiceCategory category) {
        return category.name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private String buildProviderTitle(String currentTitle, String message) {
        if (hasText(currentTitle)) {
            String cleaned = currentTitle.trim().replaceAll("\\s+", " ");
            if (cleaned.length() > 64) {
                cleaned = cleaned.substring(0, 64).trim();
            }
            return cleaned + " | Fast & Reliable";
        }

        ServiceCategory inferred = inferCategoryFromIssue(message);
        if (inferred == null) {
            return "Trusted Local Service | Quick Response";
        }
        return capitalizeWords(toDisplayCategory(inferred)) + " Service | Quick Response";
    }

    private String buildProviderDescription(String currentDescription) {
        String intro = hasText(currentDescription)
                ? currentDescription.trim()
                : "Professional local service with transparent pricing and clear communication.";

        if (intro.length() > 180) {
            intro = intro.substring(0, 180).trim();
        }

        return intro + "\n- Fast response and confirmed arrival window"
                + "\n- Clear scope before work starts"
                + "\n- Customer-first support with status updates";
    }

    private String capitalizeWords(String value) {
        String[] parts = value.split(" ");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(part.substring(0, 1).toUpperCase(Locale.ROOT));
            if (part.length() > 1) {
                builder.append(part.substring(1));
            }
        }
        return builder.toString();
    }

    private String normalizeDate(String rawDate) {
        if (!hasText(rawDate)) {
            return "";
        }
        try {
            LocalDate parsed = LocalDate.parse(rawDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
            return parsed.toString();
        } catch (DateTimeParseException ex) {
            return "";
        }
    }

    private boolean containsAny(String text, List<String> tokens) {
        for (String token : tokens) {
            if (text.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private String normalizeText(String raw) {
        String safe = sanitizeLong(raw).toLowerCase(Locale.ROOT);
        return safe.length() > MAX_INPUT_LENGTH ? safe.substring(0, MAX_INPUT_LENGTH) : safe;
    }

    private String sanitizeShort(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim().replaceAll("\\s+", " ");
        return trimmed.length() > 100 ? trimmed.substring(0, 100) : trimmed;
    }

    private String sanitizeLong(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim().replaceAll("\\s+", " ");
        return trimmed.length() > MAX_INPUT_LENGTH ? trimmed.substring(0, MAX_INPUT_LENGTH) : trimmed;
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
