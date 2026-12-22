package com.kineticassist.app.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public final class ImageUtils {

    private static final int MAX_DIMENSION = 1000;

    private ImageUtils() {
    }

    public static String uriToBase64(Context context, Uri uri) throws Exception {
        Bitmap bitmap;
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(stream, null, options);
            options.inSampleSize = calculateSampleSize(options.outWidth, options.outHeight);
            options.inJustDecodeBounds = false;
            try (InputStream second = context.getContentResolver().openInputStream(uri)) {
                bitmap = BitmapFactory.decodeStream(second, null, options);
            }
        }
        if (bitmap == null) {
            throw new IllegalStateException("Could not read the selected image");
        }
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 60, output);
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP);
    }

    private static int calculateSampleSize(int width, int height) {
        int sample = 1;
        while (width / sample > MAX_DIMENSION || height / sample > MAX_DIMENSION) {
            sample *= 2;
        }
        return sample;
    }
}
