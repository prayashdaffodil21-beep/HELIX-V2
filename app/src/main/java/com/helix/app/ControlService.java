package com.helix.app;

import android.accessibilityservice.AccessibilityService;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.view.accessibility.AccessibilityEvent;

public class ControlService extends AccessibilityService {
    private static volatile ControlService instance;
    private boolean flashlightOn = false;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Screen content is not inspected.
    }

    @Override
    public void onInterrupt() {
        // No ongoing accessibility feedback to interrupt.
    }

    public static void lockPhone() {
        ControlService service = instance;
        if (service != null) {
            service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
        }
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

                if (Boolean.TRUE.equals(hasFlash)
                        && facing != null
                        && facing == CameraCharacteristics.LENS_FACING_BACK) {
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
        if (instance == this) instance = null;
        super.onDestroy();
    }
}
