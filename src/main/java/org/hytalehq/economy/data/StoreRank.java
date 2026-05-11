package org.hytalehq.economy.data;

import java.util.ArrayList;
import java.util.List;

public class StoreRank {

    private String id;
    private String name;
    private String description;
    private int tier;
    private long gemPrice;
    private String requiredRank;
    private List<String> commands;

    public StoreRank() {
        this.commands = new ArrayList<>();
    }

    public StoreRank(String id, String name, String description, int tier,
                     long gemPrice, String requiredRank, List<String> commands) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.tier = tier;
        this.gemPrice = gemPrice;
        this.requiredRank = requiredRank;
        this.commands = commands != null ? commands : new ArrayList<>();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public int getTier() { return tier; }
    public void setTier(int tier) { this.tier = tier; }

    public long getGemPrice() { return gemPrice; }
    public void setGemPrice(long gemPrice) { this.gemPrice = gemPrice; }

    public String getRequiredRank() { return requiredRank; }
    public void setRequiredRank(String requiredRank) { this.requiredRank = requiredRank; }

    public List<String> getCommands() { return commands; }
    public void setCommands(List<String> commands) { this.commands = commands; }
}
