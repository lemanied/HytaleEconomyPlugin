package org.hytalehq.economy.config.models;

import java.util.List;
import java.util.Map;

public class ConfigData {
    public String version;
    public String schemaVersion = "1.0.0";
    public boolean debugMode = false;
    public CurrencyConfig currency;
    public PremiumCurrencyConfig premiumCurrency;
    public Map<String, RankConfig> ranks;
    public List<DisplayGroupConfig> displayGroups;
    public AdminShopConfig adminShop;
    public AuctionHouseConfig auctionHouse;
    public BackupConfig backup;
}
