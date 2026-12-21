package dev.parkview.viewer;

final class Motion {
    private long first = -1, last = -1;
    void reset() { first = last = -1; }
    void sample(long time, float speed, float accuracy) {
        if (!(speed >= 0 && Float.isFinite(speed) && accuracy > 0 && accuracy <= 15)
                || time <= last) {
            reset();
            return;
        }
        if (speed >= 0.2f) first = -1;
        else if (first < 0 || time - last > 2000) first = time;
        last = time;
    }
    boolean moving(long now) {
        return first < 0 && last >= 0 && now >= last && now-last <= 2000;
    }
    boolean checking(long now) {
        return first >= 0 && now >= last && now-last <= 2000 && !stationary(now);
    }
    boolean stationary(long now) {
        return first >= 0 && last-first >= 5000 && now >= last && now-last <= 2000;
    }
}
