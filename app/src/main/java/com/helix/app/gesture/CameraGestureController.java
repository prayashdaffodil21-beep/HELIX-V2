package com.helix.app.gesture;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Size;

import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.LifecycleOwner;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class CameraGestureController {
    private final Context context;
    private final LifecycleOwner lifecycleOwner;
    private final HandTrackingHelper.Listener listener;
    private ProcessCameraProvider cameraProvider;
    private ExecutorService cameraExecutor;
    private HandTrackingHelper handTracker;
    private long lastProcessed = 0L;
    private volatile boolean running = false;

    public CameraGestureController(Context context, LifecycleOwner lifecycleOwner,
                                   HandTrackingHelper.Listener listener) {
        this.context = context;
        this.lifecycleOwner = lifecycleOwner;
        this.listener = listener;
    }

    public void start() {
        if (running) return;
        running = true;
        cameraExecutor = Executors.newSingleThreadExecutor();
        try {
            handTracker = new HandTrackingHelper(context, listener);
        } catch (RuntimeException e) {
            running = false;
            stop();
            return;
        }

        ListenableFuture<ProcessCameraProvider> future =
                ProcessCameraProvider.getInstance(context);
        future.addListener(() -> {
            if (!running) return;
            try {
                cameraProvider = future.get();
                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(480, 640))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(cameraExecutor, this::analyze);
                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(
                        lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, analysis);
            } catch (Exception e) {
                running = false;
                stop();
            }
        }, ContextCompat.getMainExecutor(context));
    }

    private void analyze(ImageProxy image) {
        try {
            if (!running) return;
            long now = System.currentTimeMillis();
            if (now - lastProcessed < 100L) return;
            lastProcessed = now;

            Bitmap bitmap = ImageUtils.toBitmap(image);
            if (bitmap != null) {
                try {
                    if (handTracker != null) handTracker.processFrame(bitmap, now);
                } finally {
                    bitmap.recycle();
                }
            }
        } finally {
            image.close();
        }
    }

    public void stop() {
        running = false;
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
            cameraProvider = null;
        }
        if (handTracker != null) {
            handTracker.close();
            handTracker = null;
        }
        if (cameraExecutor != null) {
            cameraExecutor.shutdown();
            cameraExecutor = null;
        }
    }
}
