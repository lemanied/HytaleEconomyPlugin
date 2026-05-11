package org.hytalehq.economy.automessenger.model;

import java.util.ArrayList;
import java.util.List;

public class AnnouncementConfig {
    private boolean enabled;
    private List<String> messages;

    public AnnouncementConfig() {
        this.messages = new ArrayList<>();
    }

    public AnnouncementConfig(boolean enabled, List<String> messages) {
        this.enabled = enabled;
        this.messages = messages != null ? messages : new ArrayList<>();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public List<String> getMessages() {
        return messages;
    }

    public void setMessages(List<String> messages) {
        this.messages = messages != null ? messages : new ArrayList<>();
    }

    public boolean hasMessages() {
        return messages != null && !messages.isEmpty();
    }

    public boolean isValid() {
        return enabled && hasMessages();
    }
}
