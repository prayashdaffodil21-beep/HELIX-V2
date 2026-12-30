package com.helix.app.gesture;

public class GestureEngine {
    public interface Listener {
        void onLockGesture();
        void onSnapGesture();
    }

    private final Listener listener;
    private boolean armedByOpenHand = false;
    private long lastLockTime = 0L;
    private long lastSnapTime = 0L;

    private static final long LOCK_COOLDOWN_MS = 2500L;
    private static final long SNAP_COOLDOWN_MS = 1000L;

    public GestureEngine(Listener listener) {
        this.listener = listener;
    }

    public void processGesture(boolean openHand, boolean closedFist, boolean snapDetected) {
        long now = System.currentTimeMillis();

        if (openHand) armedByOpenHand = true;

        if (armedByOpenHand && closedFist && now - lastLockTime >= LOCK_COOLDOWN_MS) {
            armedByOpenHand = false;
            lastLockTime = now;
            if (listener != null) listener.onLockGesture();
        }

        if (snapDetected && now - lastSnapTime >= SNAP_COOLDOWN_MS) {
            lastSnapTime = now;
            if (listener != null) listener.onSnapGesture();
        }
    }

    public void reset() {
        armedByOpenHand = false;
        lastLockTime = 0L;
        lastSnapTime = 0L;
    }
}
