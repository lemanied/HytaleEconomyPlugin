package org.hytalehq.economy.kits.model;

import java.util.ArrayList;
import java.util.List;

public class KitDefinition {

    private String name;
    private String description;
    private String permission;
    private String claimMode;
    private long cooldownSeconds;
    private List<KitItem> items;

    public static KitDefinition createDefault() {
        KitDefinition kit = new KitDefinition();
        kit.name = "Starter Kit";
        kit.description = "Essential items to get started";
        kit.permission = null;
        kit.claimMode = "one_time";
        kit.cooldownSeconds = 86400;
        kit.items = new ArrayList<>();
        kit.items.add(new KitItem("Weapon_Copper_Sword", 1));
        kit.items.add(new KitItem("Food_Bread", 16));
        return kit;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getPermission() {
        return permission;
    }

    public String getClaimMode() {
        return claimMode;
    }

    public long getCooldownSeconds() {
        return cooldownSeconds;
    }

    public List<KitItem> getItems() {
        return items;
    }

    public static class KitItem {
        private String itemId;
        private int amount;

        public KitItem() {}

        public KitItem(String itemId, int amount) {
            this.itemId = itemId;
            this.amount = amount;
        }

        public String getItemId() {
            return itemId;
        }

        public int getAmount() {
            return amount;
        }
    }
}
