package org.hytalehq.economy.automessenger.service;

import com.hypixel.hytale.server.core.universe.world.World;
import org.hytalehq.economy.automessenger.config.ConfigManager;
import org.hytalehq.economy.automessenger.model.AnnouncementType;
import org.hytalehq.economy.automessenger.model.IntervalConfig;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class BroadcastScheduler {

    private static final Logger LOGGER = Logger.getLogger(BroadcastScheduler.class.getName());

    private final World world;
    private final ConfigManager configManager;
    private final MessageProcessor messageProcessor;
    private final BroadcastService broadcastService;

    private ScheduledExecutorService scheduler;
    private ScheduledFuture<?> currentTask;
    private long nextBroadcastTime;
    private boolean running;
    private boolean paused;

    public BroadcastScheduler(World world, ConfigManager configManager,
                             MessageProcessor messageProcessor, BroadcastService broadcastService) {
        this.world = world;
        this.configManager = configManager;
        this.messageProcessor = messageProcessor;
        this.broadcastService = broadcastService;
        this.running = false;
        this.paused = false;
        this.nextBroadcastTime = 0;
    }

    public void start() {
        if (running) {
            LOGGER.warning("Scheduler already running");
            return;
        }

        try {
            scheduler = Executors.newSingleThreadScheduledExecutor();
            running = true;
            scheduleNext();
            LOGGER.info("Broadcast scheduler started");
        } catch (Exception e) {
            LOGGER.severe("Failed to start scheduler: " + e.getMessage());
            running = false;
        }
    }

    public void stop() {
        if (!running) {
            return;
        }

        running = false;
        paused = false;

        if (currentTask != null && !currentTask.isCancelled()) {
            currentTask.cancel(false);
            currentTask = null;
        }

        if (scheduler != null && !scheduler.isShutdown()) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        LOGGER.info("Broadcast scheduler stopped");
    }

    public void pause() {
        if (!running || paused) {
            return;
        }

        paused = true;

        if (currentTask != null && !currentTask.isCancelled()) {
            currentTask.cancel(false);
            currentTask = null;
        }

        LOGGER.info("Scheduler paused");
    }

    public void resume() {
        if (!running || !paused) {
            return;
        }

        paused = false;
        scheduleNext();
        LOGGER.info("Scheduler resumed");
    }

    public void scheduleNext() {
        if (!running || paused) {
            return;
        }

        if (currentTask != null && !currentTask.isCancelled()) {
            currentTask.cancel(false);
        }

        try {
            IntervalConfig intervals = configManager.getIntervals();
            int delaySeconds = intervals.getRandomInterval();

            nextBroadcastTime = System.currentTimeMillis() + (delaySeconds * 1000L);

            currentTask = scheduler.schedule(() -> executeBroadcast(), delaySeconds, TimeUnit.SECONDS);

            LOGGER.info("Next broadcast scheduled in " + delaySeconds + " seconds");
        } catch (Exception e) {
            LOGGER.severe("Failed to schedule next broadcast: " + e.getMessage());
        }
    }

    public void broadcastNow(AnnouncementType type) {
        if (!running) {
            LOGGER.warning("Cannot broadcast - scheduler not running");
            return;
        }

        try {
            world.execute(() -> {
                executeBroadcast(type);
            });
        } catch (Exception e) {
            LOGGER.severe("Failed to execute manual broadcast: " + e.getMessage());
        }
    }

    private void executeBroadcast() {
        try {
            AnnouncementType type = messageProcessor.getNextAnnouncementType();

            if (type == null) {
                LOGGER.warning("No announcement types available for broadcast");
                scheduleNext();
                return;
            }

            executeBroadcast(type);
            scheduleNext();

        } catch (Exception e) {
            LOGGER.severe("Error during broadcast execution: " + e.getMessage());
            scheduleNext();
        }
    }

    private void executeBroadcast(AnnouncementType type) {
        try {
            String message = messageProcessor.processMessage(type);

            if (message == null || message.isEmpty()) {
                LOGGER.warning("No message generated for type: " + type.getKey());
                return;
            }

            broadcastService.broadcast(message);
            broadcastService.logBroadcast(type, message);
            messageProcessor.advanceRotation();

        } catch (Exception e) {
            LOGGER.severe("Error broadcasting message for type " + type.getKey() + ": " + e.getMessage());
        }
    }

    public long getNextBroadcastTime() {
        return nextBroadcastTime;
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isPaused() {
        return paused;
    }
}
