public class Stopwatch {
    private long startTime;
    private long endTime;
    private boolean running;
    private long accumulatedTime; // store elapsed time when stopped

    public void start() {
        if (!running) {
            startTime = System.currentTimeMillis();
            running = true;
        }
    }

    public void stop() {
        if (running) {
            endTime = System.currentTimeMillis();
            accumulatedTime += (endTime - startTime);
            running = false;
        }
    }

    public void reset() {
        running = false;
        accumulatedTime = 0;
        startTime = 0;
        endTime = 0;
    }

    public long getElapsedTime() {
        if (running) {
            return accumulatedTime + (System.currentTimeMillis() - startTime);
        } else {
            return accumulatedTime;
        }
    }
}
