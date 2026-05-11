package org.hytalehq.economy.automessenger.service;

import org.hytalehq.economy.automessenger.config.ConfigManager;
import org.hytalehq.economy.automessenger.model.AnnouncementConfig;
import org.hytalehq.economy.automessenger.model.AnnouncementType;
import org.hytalehq.economy.automessenger.model.BroadcastState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Logger;

public class MessageProcessor {

    private static final Logger LOGGER = Logger.getLogger(MessageProcessor.class.getName());

    private final ConfigManager configManager;
    private final BroadcastState broadcastState;
    private List<AnnouncementType> enabledTypes;

    public MessageProcessor(ConfigManager configManager) {
        this.configManager = configManager;
        this.broadcastState = new BroadcastState();
        updateEnabledTypes();
    }

    private void updateEnabledTypes() {
        enabledTypes = new ArrayList<>();
        Map<AnnouncementType, AnnouncementConfig> announcements = configManager.getAnnouncements();

        for (Map.Entry<AnnouncementType, AnnouncementConfig> entry : announcements.entrySet()) {
            if (entry.getValue().isValid()) {
                enabledTypes.add(entry.getKey());
            }
        }

        if (enabledTypes.isEmpty()) {
            LOGGER.warning("No enabled announcement types found");
        }
    }

    public AnnouncementType getNextAnnouncementType() {
        updateEnabledTypes();

        if (enabledTypes.isEmpty()) {
            return null;
        }

        int index = broadcastState.getRotationIndex();
        if (index >= enabledTypes.size()) {
            index = 0;
            broadcastState.setRotationIndex(0);
        }

        AnnouncementType type = enabledTypes.get(index);
        broadcastState.setCurrentType(type);

        return type;
    }

    public void advanceRotation() {
        updateEnabledTypes();
        broadcastState.advanceRotation(enabledTypes.size());
    }

    public String selectRandomMessage(List<String> messages) {
        if (messages == null || messages.isEmpty()) {
            return null;
        }

        if (messages.size() == 1) {
            return messages.get(0);
        }

        int index = ThreadLocalRandom.current().nextInt(messages.size());
        return messages.get(index);
    }

    public String getMessageForType(AnnouncementType type) {
        if (type == null) {
            return null;
        }

        AnnouncementConfig config = configManager.getAnnouncements().get(type);
        if (config == null || !config.hasMessages()) {
            return null;
        }

        return selectRandomMessage(config.getMessages());
    }

    public void reset() {
        broadcastState.reset();
    }

    public BroadcastState getBroadcastState() {
        return broadcastState;
    }

    public List<AnnouncementType> getEnabledTypes() {
        updateEnabledTypes();
        return new ArrayList<>(enabledTypes);
    }

    public String replacePlaceholders(String message, Map<String, String> placeholderValues) {
        if (message == null) {
            return null;
        }

        if (placeholderValues == null || placeholderValues.isEmpty()) {
            return message.replaceAll("\\{[^}]+\\}", "");
        }

        String result = message;

        for (Map.Entry<String, String> entry : placeholderValues.entrySet()) {
            String placeholder = "{" + entry.getKey() + "}";
            String value = entry.getValue() != null ? entry.getValue() : "";
            result = result.replace(placeholder, value);
        }

        result = result.replaceAll("\\{[^}]+\\}", "");

        return result;
    }

    public Map<String, String> getPlaceholderValues() {
        return new java.util.HashMap<>(configManager.getPlaceholders());
    }

    public String processMessage(AnnouncementType type) {
        if (type == null) {
            return null;
        }

        String template = getMessageForType(type);
        if (template == null) {
            return null;
        }

        return processMessage(template);
    }

    public String processMessage(String template) {
        if (template == null) {
            return null;
        }

        Map<String, String> values = getPlaceholderValues();
        String message = replacePlaceholders(template, values);
        return applyFormatting(message);
    }

    public String applyFormatting(String message) {
        if (message == null) {
            return null;
        }

        String prefix = configManager.getFormatting().getPrefix();
        if (prefix != null && !prefix.isEmpty()) {
            return prefix + message;
        }

        return message;
    }
}
