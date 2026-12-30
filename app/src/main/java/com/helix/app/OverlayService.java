package com.helix.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.pm.ServiceInfo;
import android.os.Build;

import androidx.lifecycle.LifecycleService;

import com.helix.app.gesture.CameraGestureController;
import com.helix.app.gesture.GestureEngine;
import com.helix.app.gesture.HelixGestureActions;

public class OverlayService extends LifecycleService {
    private static final String CHANNEL_ID = "helix_v2_channel";
    private CameraGestureController cameraController;
    private GestureEngine gestureEngine;
    private HelixGestureActions actions;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();

        Notification notification = new Notification.Builder(this, CHANNEL_ID)
                .setContentTitle("HELIX V2")
                .setContentText("Gesture recognition is active")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setOngoing(true)
                .build();

        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(2001, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA);
        } else {
            startForeground(2001, notification);
        }

        actions = new HelixGestureActions();
        gestureEngine = new GestureEngine(new GestureEngine.Listener() {
            @Override
            public void onLockGesture() {
                actions.onLockGesture();
            }

            @Override
            public void onSnapGesture() {
                actions.onSnapGesture();
            }
        });

        cameraController = new CameraGestureController(
                this,
                this,
                (openHand, closedFist, snapDetected) ->
                        gestureEngine.processGesture(openHand, closedFist, snapDetected)
        );
        cameraController.start();
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "HELIX Gesture Service", NotificationManager.IMPORTANCE_LOW);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) manager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onDestroy() {
        if (cameraController != null) {
            cameraController.stop();
            cameraController = null;
        }
        if (gestureEngine != null) {
            gestureEngine.reset();
            gestureEngine = null;
        }
        actions = null;
        super.onDestroy();
    }
}
