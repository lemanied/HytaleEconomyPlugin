package org.hytalehq.economy.automessenger.model;

public class BroadcastState {
    private AnnouncementType currentType;
    private int rotationIndex;
    private long lastBroadcastTime;
    private long nextBroadcastTime;
    private boolean paused;

    public BroadcastState() {
        this.rotationIndex = 0;
        this.paused = false;
        this.lastBroadcastTime = 0;
        this.nextBroadcastTime = 0;
    }

    public AnnouncementType getCurrentType() {
        return currentType;
    }

    public void setCurrentType(AnnouncementType currentType) {
        this.currentType = currentType;
    }

    public int getRotationIndex() {
        return rotationIndex;
    }

    public void setRotationIndex(int rotationIndex) {
        this.rotationIndex = rotationIndex;
    }

    public void advanceRotation(int maxIndex) {
        if (maxIndex <= 0) {
            this.rotationIndex = 0;
            return;
        }
        this.rotationIndex = (this.rotationIndex + 1) % maxIndex;
    }

    public long getLastBroadcastTime() {
        return lastBroadcastTime;
    }

    public void setLastBroadcastTime(long lastBroadcastTime) {
        this.lastBroadcastTime = lastBroadcastTime;
    }

    public long getNextBroadcastTime() {
        return nextBroadcastTime;
    }

    public void setNextBroadcastTime(long nextBroadcastTime) {
        this.nextBroadcastTime = nextBroadcastTime;
    }

    public boolean isPaused() {
        return paused;
    }

    public void setPaused(boolean paused) {
        this.paused = paused;
    }

    public void reset() {
        this.currentType = null;
        this.rotationIndex = 0;
        this.lastBroadcastTime = 0;
        this.nextBroadcastTime = 0;
        this.paused = false;
    }
}
