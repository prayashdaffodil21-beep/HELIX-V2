package com.helix.app;

import android.accessibilityservice.AccessibilityService;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityEvent;

public class ControlService extends AccessibilityService {
    private static volatile ControlService instance;
    private boolean flashlightOn = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Only the Recent Apps screen is searched after a user gesture.
    }

    @Override
    public void onInterrupt() {
    }

    public static void lockPhone() {
        ControlService service = instance;
        if (service != null) service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
    }

    public static void clearRecentAppsAndLock() {
        ControlService service = instance;
        if (service == null) return;
        service.performGlobalAction(GLOBAL_ACTION_RECENTS);
        service.handler.postDelayed(() -> {
            boolean cleared = service.clickClearAll(service.getRootInActiveWindow());
            service.handler.postDelayed(
                    () -> service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN),
                    cleared ? 650L : 1200L
            );
        }, 900L);
    }

    private boolean clickClearAll(AccessibilityNodeInfo node) {
        if (node == null) return false;
        CharSequence text = node.getText();
        CharSequence description = node.getContentDescription();
        String label = ((text == null ? "" : text.toString()) + " " +
                (description == null ? "" : description.toString())).toLowerCase();

        if (label.contains("clear all") || label.contains("close all")) {
            if (node.isClickable() &&
                    node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                if (child != null && child.isClickable() &&
                        child.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
            }
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            if (clickClearAll(node.getChild(i))) return true;
        }
        return false;
    }

    public static void toggleFlashlight() {
        ControlService service = instance;
        if (service == null) return;
        try {
            CameraManager manager = (CameraManager) service.getSystemService(CAMERA_SERVICE);
            if (manager == null) return;
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics characteristics = manager.getCameraCharacteristics(id);
                Boolean hasFlash = characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                Integer facing = characteristics.get(CameraCharacteristics.LENS_FACING);
                if (Boolean.TRUE.equals(hasFlash) && facing != null &&
                        facing == CameraCharacteristics.LENS_FACING_BACK) {
                    boolean next = !service.flashlightOn;
                    manager.setTorchMode(id, next);
                    service.flashlightOn = next;
                    return;
                }
            }
        } catch (Exception ignored) {
            service.flashlightOn = false;
        }
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (instance == this) instance = null;
        super.onDestroy();
    }
}