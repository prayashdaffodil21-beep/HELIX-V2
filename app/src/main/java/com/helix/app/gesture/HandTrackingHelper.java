package com.helix.app.gesture;

import android.content.Context;
import android.graphics.Bitmap;

import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;

import java.util.List;

public class HandTrackingHelper {
    public interface Listener {
        void onGesture(boolean openHand, boolean closedFist, boolean snapDetected);
    }

    private HandLandmarker landmarker;
    private final Listener listener;
    private long lastFrameTime = 0L;
    private long lastSnapTime = 0L;
    private long previousDistanceTime = 0L;
    private boolean previousPinch = false;

    public HandTrackingHelper(Context context, Listener listener) {
        this.listener = listener;
        BaseOptions baseOptions = BaseOptions.builder()
                .setModelAssetPath("hand_landmarker.task")
                .build();

        HandLandmarker.HandLandmarkerOptions options =
                HandLandmarker.HandLandmarkerOptions.builder()
                        .setBaseOptions(baseOptions)
                        .setRunningMode(RunningMode.VIDEO)
                        .setNumHands(1)
                        .setMinHandDetectionConfidence(0.6f)
                        .setMinTrackingConfidence(0.6f)
                        .build();

        landmarker = HandLandmarker.createFromOptions(context, options);
    }

    public void processFrame(Bitmap bitmap, long timestamp) {
        if (landmarker == null || bitmap == null) return;
        if (timestamp <= lastFrameTime) timestamp = lastFrameTime + 1L;
        lastFrameTime = timestamp;

        MPImage image = new BitmapImageBuilder(bitmap).build();
        try {
            HandLandmarkerResult result = landmarker.detectForVideo(image, timestamp);
            if (result.landmarks().isEmpty()) {
                previousPinch = false;
                previousDistanceTime = 0L;
                return;
            }

            List<NormalizedLandmark> points = result.landmarks().get(0);
            if (points.size() < 21) return;

            boolean index = fingerExtended(points, 8, 6);
            boolean middle = fingerExtended(points, 12, 10);
            boolean ring = fingerExtended(points, 16, 14);
            boolean pinky = fingerExtended(points, 20, 18);

            boolean openHand = index && middle && ring && pinky;
            boolean closedFist = !index && !middle && !ring && !pinky;

            float dx = points.get(4).x() - points.get(12).x();
            float dy = points.get(4).y() - points.get(12).y();
            float distance = (float) Math.sqrt(dx * dx + dy * dy);
            boolean snap = detectPinchRelease(distance, timestamp);

            if (listener != null) listener.onGesture(openHand, closedFist, snap);
        } finally {
            image.close();
        }
    }

    private boolean fingerExtended(List<NormalizedLandmark> points, int tip, int pip) {
        return points.get(tip).y() < points.get(pip).y();
    }

    private boolean detectPinchRelease(float distance, long now) {
        boolean pinch = distance < 0.055f;
        boolean detected = previousPinch && !pinch
                && previousDistanceTime > 0L
                && now - previousDistanceTime <= 180L
                && now - lastSnapTime >= 1000L;

        if (detected) lastSnapTime = now;
        previousPinch = pinch;
        previousDistanceTime = now;
        return detected;
    }

    public void close() {
        if (landmarker != null) {
            landmarker.close();
            landmarker = null;
        }
    }
}
