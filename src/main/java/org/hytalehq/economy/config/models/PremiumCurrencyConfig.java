package org.hytalehq.economy.config.models;

public class PremiumCurrencyConfig {

    public boolean enabled = true;

    public String name = "Gems";

    public String namePlural = "Gems";

    public boolean passiveRewardsEnabled = true;

    public long passiveRewardAmount = 1;

    public int passiveRewardIntervalMinutes = 10;

    public String formatAmount(long amount) {
        String currencyName = (amount == 1) ? name : namePlural;
        return amount + " " + currencyName;
    }
}
