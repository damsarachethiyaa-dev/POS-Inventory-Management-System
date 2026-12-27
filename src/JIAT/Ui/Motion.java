package JIAT.Ui;

import java.util.function.DoubleConsumer;
import javax.swing.Timer;

/** Short, calm movements that show what changed. */
final class Motion {

    private Motion() {
    }

    /** Calls step with values from 0 to 1, slowing down at the end. Stop the timer to interrupt it. */
    static Timer run(int milliseconds, DoubleConsumer step, Runnable end) {
        long start = System.nanoTime();
        Timer timer = new Timer(8, null);
        timer.addActionListener(e -> {
            double t = Math.min(1, (System.nanoTime() - start) / 1e6 / milliseconds);
            step.accept(1 - Math.pow(1 - t, 3));
            if (t >= 1) {
                timer.stop();
                if (end != null) {
                    end.run();
                }
            }
        });
        timer.setInitialDelay(0);
        timer.start();
        return timer;
    }
}
