package com.zesty.craft.core;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Loads validated encoded modules through the native decoder. */
public final class LibLoader {
    private static final String TAG = "LibLoader";
    private static final Pattern MODULE_NAME = Pattern.compile("zc_[0-9]{2}\\.bin");
    private static final Map<String, byte[]> CACHE = new HashMap<>();

    private LibLoader() {}

    public static synchronized String loadText(Context ctx, String binName) {
        byte[] raw = loadBytes(ctx, binName);
        return raw == null ? null : new String(raw, StandardCharsets.UTF_8);
    }

    public static synchronized byte[] loadBytes(Context ctx, String binName) {
        if (ctx == null || binName == null || !MODULE_NAME.matcher(binName).matches()) {
            return null;
        }
        byte[] cached = CACHE.get(binName);
        if (cached != null) return cached.clone();
        try {
            if (!NativeBridge.isSafeEnv(ctx)) {
                Log.w(TAG, "debugger detected; refusing module load");
                return null;
            }
            AssetManager assets = ctx.getApplicationContext().getAssets();
            byte[] decoded = NativeBridge.decodeModule(assets, binName);
            if (decoded == null || decoded.length == 0) return null;
            CACHE.put(binName, decoded.clone());
            return decoded;
        } catch (LinkageError | RuntimeException e) {
            Log.e(TAG, "Module load failed", e);
            return null;
        }
    }

    public static String manifest(Context ctx) {
        if (ctx == null) return "";
        try (InputStream input = ctx.getAssets().open("lib/manifest.zc");
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[1024];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            return output.toString(StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            Log.e(TAG, "Manifest load failed", e);
            return "";
        }
    }

    public static synchronized void clearCache() {
        for (byte[] value : CACHE.values()) {
            java.util.Arrays.fill(value, (byte) 0);
        }
        CACHE.clear();
    }
}
