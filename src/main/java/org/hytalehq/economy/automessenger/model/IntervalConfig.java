package org.hytalehq.economy.automessenger.model;

import java.util.concurrent.ThreadLocalRandom;

public class IntervalConfig {
    private int minSeconds;
    private int maxSeconds;

    public IntervalConfig() {
    }

    public IntervalConfig(int minSeconds, int maxSeconds) {
        this.minSeconds = minSeconds;
        this.maxSeconds = maxSeconds;
    }

    public int getMinSeconds() {
        return minSeconds;
    }

    public void setMinSeconds(int minSeconds) {
        this.minSeconds = minSeconds;
    }

    public int getMaxSeconds() {
        return maxSeconds;
    }

    public void setMaxSeconds(int maxSeconds) {
        this.maxSeconds = maxSeconds;
    }

    public int getRandomInterval() {
        if (minSeconds >= maxSeconds) {
            return minSeconds;
        }
        return ThreadLocalRandom.current().nextInt(minSeconds, maxSeconds + 1);
    }

    public boolean isValid() {
        return minSeconds > 0 && maxSeconds > 0 && minSeconds <= maxSeconds;
    }
}
