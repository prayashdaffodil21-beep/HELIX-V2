package com.helix.app.gesture;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageFormat;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.graphics.YuvImage;

import androidx.camera.core.ImageProxy;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

public final class ImageUtils {
    private ImageUtils() {}

    public static Bitmap toBitmap(ImageProxy image) {
        if (image == null || image.getFormat() != ImageFormat.YUV_420_888) return null;

        int width = image.getWidth();
        int height = image.getHeight();
        ImageProxy.PlaneProxy[] planes = image.getPlanes();
        if (planes.length < 3) return null;

        byte[] nv21 = new byte[width * height * 3 / 2];
        copyPlane(planes[0], width, height, nv21, 0);
        copyChroma(planes[2], planes[1], width / 2, height / 2,
                nv21, width * height);

        try {
            YuvImage yuv = new YuvImage(nv21, ImageFormat.NV21, width, height, null);
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            if (!yuv.compressToJpeg(new Rect(0, 0, width, height), 82, output)) return null;

            byte[] jpeg = output.toByteArray();
            Bitmap bitmap = BitmapFactory.decodeByteArray(jpeg, 0, jpeg.length);
            if (bitmap == null) return null;

            int rotation = image.getImageInfo().getRotationDegrees();
            if (rotation == 0) return bitmap;

            Matrix matrix = new Matrix();
            matrix.postRotate(rotation);
            Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            if (rotated != bitmap) bitmap.recycle();
            return rotated;
        } catch (Exception e) {
            return null;
        }
    }

    private static void copyPlane(ImageProxy.PlaneProxy plane, int width, int height,
                                  byte[] out, int offset) {
        ByteBuffer buffer = plane.getBuffer().duplicate();
        int base = buffer.position();
        int rowStride = plane.getRowStride();
        int pixelStride = plane.getPixelStride();
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                out[offset + row * width + col] =
                        buffer.get(base + row * rowStride + col * pixelStride);
            }
        }
    }

    private static void copyChroma(ImageProxy.PlaneProxy vPlane, ImageProxy.PlaneProxy uPlane,
                                   int width, int height, byte[] out, int offset) {
        ByteBuffer v = vPlane.getBuffer().duplicate();
        ByteBuffer u = uPlane.getBuffer().duplicate();
        int vBase = v.position();
        int uBase = u.position();
        int index = offset;
        for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
                out[index++] = v.get(vBase + row * vPlane.getRowStride()
                        + col * vPlane.getPixelStride());
                out[index++] = u.get(uBase + row * uPlane.getRowStride()
                        + col * uPlane.getPixelStride());
            }
        }
    }
}
