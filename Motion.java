package dev.parkview.viewer;

final class Motion {
    private long first = -1, last = -1;
    void reset() { first = last = -1; }
    void sample(long time, float speed, float accuracy) {
        if (!(speed >= 0 && speed < 0.5 && accuracy > 0 && accuracy <= 25)
                || time <= last) {
            reset();
            return;
        }
        if (first < 0 || time - last > 3000) first = time;
        last = time;
    }
    boolean stationary(long now) {
        return first >= 0 && last-first >= 5000 && now >= last && now-last <= 3000;
    }
}
