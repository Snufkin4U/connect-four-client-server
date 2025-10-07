package org.example;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

// class: a timer that can be reset (used for turn timeout in the game)
public class ResettableTimer {
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private ScheduledFuture<?> futureTask;
    private final Runnable task;
    private final long delay;
    private final TimeUnit unit;

    // constructor: saves the task and the time settings
    public ResettableTimer(Runnable task, long delay, TimeUnit unit) {
        this.task = task;
        this.delay = delay;
        this.unit = unit;
    }

    // reset the timer: cancel old task and schedule new one
    public synchronized void reset() {
        cancel();
        futureTask = scheduler.schedule(task, delay, unit);
    }

    // cancel the timer if it is still running
    public synchronized void cancel() {
        if (futureTask != null && !futureTask.isDone()) {
            futureTask.cancel(false);
        }
    }

    // shutdown the scheduler when no longer needed
    public void shutdown() {
        scheduler.shutdown();
    }
}
