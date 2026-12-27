package JIAT.Ui;

import JIAT.Common.Log;
import JIAT.Common.UserMessage;
import java.awt.Component;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

/** Runs database work in the background so the window never freezes. */
final class Async {

    private Async() {
    }

    /** Problems are shown as a short message at the bottom of the window. */
    static <T> void run(Component where, Callable<T> work, Consumer<T> done) {
        run(where, work, done, message -> Toast.show(where, message));
    }

    static <T> void run(Component where, Callable<T> work, Consumer<T> done, Consumer<String> problem) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override
            protected void done() {
                T result;
                try {
                    result = get();
                } catch (InterruptedException e) {
                    return;
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    if (!(cause instanceof UserMessage) || cause.getCause() != null) {
                        Log.problem("Background work failed", cause);
                    }
                    problem.accept(cause instanceof UserMessage ? cause.getMessage()
                            : "Something went wrong. Details are in " + Log.file() + ".");
                    return;
                }
                done.accept(result);
            }
        }.execute();
    }
}
