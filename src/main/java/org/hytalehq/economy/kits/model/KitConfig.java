package org.hytalehq.economy.kits.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class KitConfig {

    private String uiTitle;
    private String uiSubtitle;
    private Map<String, KitDefinition> kits;
    private String maxStackBehavior;

    public static KitConfig createDefault() {
        KitConfig config = new KitConfig();
        config.uiTitle = "Kits";
        config.uiSubtitle = "Claim your kits!";
        config.kits = new LinkedHashMap<>();
        config.kits.put("starter", KitDefinition.createDefault());
        config.maxStackBehavior = "split";
        return config;
    }

    public String getUiTitle() {
        return uiTitle;
    }

    public String getUiSubtitle() {
        return uiSubtitle;
    }

    public Map<String, KitDefinition> getKits() {
        return kits;
    }

    public KitDefinition getKit(String kitId) {
        return kits != null ? kits.get(kitId) : null;
    }

    public String getMaxStackBehavior() {
        return maxStackBehavior;
    }
}
