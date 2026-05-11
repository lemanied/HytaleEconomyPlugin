package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.List;

public class Nametag {

    private String id;
    private String name;
    private String prefix;
    private List<String> commands;
    private List<String> removeCommands;
    private long price;
    private String currencyType;
    private String achievementId;

    public Nametag() {
        this.commands = new ArrayList<>();
        this.removeCommands = new ArrayList<>();
        this.price = -1;
        this.currencyType = "gems";
    }

    public Nametag(String id, String name, String prefix,
                   List<String> commands, List<String> removeCommands,
                   long price, String currencyType, String achievementId) {
        this.id = id;
        this.name = name;
        this.prefix = prefix;
        this.commands = commands != null ? commands : new ArrayList<>();
        this.removeCommands = removeCommands != null ? removeCommands : new ArrayList<>();
        this.price = price;
        this.currencyType = currencyType != null ? currencyType : "gems";
        this.achievementId = achievementId;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPrefix() { return prefix; }
    public void setPrefix(String prefix) { this.prefix = prefix; }

    public List<String> getCommands() { return commands; }
    public void setCommands(List<String> commands) { this.commands = commands; }

    public List<String> getRemoveCommands() { return removeCommands; }
    public void setRemoveCommands(List<String> removeCommands) { this.removeCommands = removeCommands; }

    public long getPrice() { return price; }
    public void setPrice(long price) { this.price = price; }

    public String getCurrencyType() { return currencyType; }
    public void setCurrencyType(String currencyType) { this.currencyType = currencyType; }

    public String getAchievementId() { return achievementId; }
    public void setAchievementId(String achievementId) { this.achievementId = achievementId; }

    public boolean isPurchasable() {
        return price >= 0;
    }

    public boolean usesGems() {
        return "gems".equalsIgnoreCase(currencyType);
    }
}
