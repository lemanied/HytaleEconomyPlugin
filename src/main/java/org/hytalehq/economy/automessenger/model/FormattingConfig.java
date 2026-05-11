package org.hytalehq.economy.automessenger.model;

public class FormattingConfig {

    private String prefix;
    private boolean clickableLinks;

    public FormattingConfig() {
        this.prefix = "[Server] ";
        this.clickableLinks = true;
    }

    public FormattingConfig(String prefix, boolean clickableLinks) {
        this.prefix = prefix;
        this.clickableLinks = clickableLinks;
    }

    public String getPrefix() {
        return prefix;
    }

    public void setPrefix(String prefix) {
        this.prefix = prefix;
    }

    public boolean isClickableLinks() {
        return clickableLinks;
    }

    public void setClickableLinks(boolean clickableLinks) {
        this.clickableLinks = clickableLinks;
    }
}
