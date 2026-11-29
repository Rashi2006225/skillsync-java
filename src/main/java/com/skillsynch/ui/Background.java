package com.skillsynch.ui;

import javafx.concurrent.Task;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Runs database work off the UI thread, then hands the result back on the UI thread. */
public final class Background {

    private Background() {
    }

    public static <T> void run(Callable<T> work, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        Task<T> task = new Task<>() {
            @Override
            protected T call() throws Exception {
                return work.call();
            }
        };
        task.setOnSucceeded(e -> onSuccess.accept(task.getValue()));
        task.setOnFailed(e -> onError.accept(task.getException()));

        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }

    /** Friendly text for the user. Our own validation messages are shown as they are. */
    public static String message(Throwable ex) {
        if (ex instanceof IllegalArgumentException) {
            return ex.getMessage();
        }
        ex.printStackTrace();
        return "Could not reach the database. Check your internet and try again.";
    }
}