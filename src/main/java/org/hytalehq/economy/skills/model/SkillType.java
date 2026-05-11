package org.hytalehq.economy.skills.model;

public enum SkillType {
    COMBAT("combat"),
    MINING("mining"),
    WOODCUTTING("woodcutting"),
    FARMING("farming"),
    FISHING("fishing"),
    CRAFTING("crafting");

    private final String id;

    SkillType(String id) {
        this.id = id;
    }

    public String getId() {
        return id;
    }

    public static SkillType fromId(String id) {
        for (SkillType type : values()) {
            if (type.id.equalsIgnoreCase(id)) {
                return type;
            }
        }
        return null;
    }
}
