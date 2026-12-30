package com.helix.app.gesture;

import com.helix.app.ControlService;

public class HelixGestureActions {
    public void onLockGesture() {
        ControlService.lockPhone();
    }

    public void onSnapGesture() {
        ControlService.toggleFlashlight();
    }
}
