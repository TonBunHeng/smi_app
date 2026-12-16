package com.smartintern.student.ui;

import android.os.Handler;
import android.os.Looper;

import com.smartintern.student.data.AppException;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Runs network work off the main thread and hands the result, or the failure, back on the main thread. */
public final class Tasks {
    private Tasks() {}

    public interface Work<R> { R run() throws Exception; }

    private static final ExecutorService pool = Executors.newCachedThreadPool();
    private static final Handler main = new Handler(Looper.getMainLooper());

    public static <R> void run(Work<R> work, Consumer<R> done, Consumer<AppException> failed) {
        pool.execute(() -> {
            try {
                R r = work.run();
                main.post(() -> done.accept(r));
            } catch (Throwable e) {
                AppException a = AppException.from(e);
                main.post(() -> failed.accept(a));
            }
        });
    }

    public static void later(Runnable r, long delayMs) { main.postDelayed(r, delayMs); }
    public static void cancel(Runnable r) { main.removeCallbacks(r); }
}
