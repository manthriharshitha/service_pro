package com.localserviceprovider.backend.dto;

import java.util.List;
import java.util.Map;

public class AssistantChatResponse {
    private String role;
    private String intent;
    private String reply;
    private List<String> suggestions;
    private Map<String, String> parameters;

    public AssistantChatResponse(String role,
                                 String intent,
                                 String reply,
                                 List<String> suggestions,
                                 Map<String, String> parameters) {
        this.role = role;
        this.intent = intent;
        this.reply = reply;
        this.suggestions = suggestions;
        this.parameters = parameters;
    }

    public String getRole() {
        return role;
    }

    public String getIntent() {
        return intent;
    }

    public String getReply() {
        return reply;
    }

    public List<String> getSuggestions() {
        return suggestions;
    }

    public Map<String, String> getParameters() {
        return parameters;
    }
}
