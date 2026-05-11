package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.List;

public class LootcrateKey {

    private String id;
    private String name;
    private String description;
    private long gemPrice;
    private List<String> commands;

    public LootcrateKey() {
        this.commands = new ArrayList<>();
    }

    public LootcrateKey(String id, String name, String description, long gemPrice, List<String> commands) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.gemPrice = gemPrice;
        this.commands = commands != null ? commands : new ArrayList<>();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getGemPrice() { return gemPrice; }
    public void setGemPrice(long gemPrice) { this.gemPrice = gemPrice; }

    public List<String> getCommands() { return commands; }
    public void setCommands(List<String> commands) { this.commands = commands; }
}
