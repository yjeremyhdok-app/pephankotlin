package com.yjorimhdok.pephan;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import androidx.activity.result.ActivityResult;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.ActivityCallback;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

@CapacitorPlugin(name = "NativeUtils")
public class NativeUtilsPlugin extends Plugin {
    private byte[] pendingSaveBytes = null;

    @PluginMethod
    public void copyText(final PluginCall call) {
        final String text = call.getString("text", "");
        final String label = call.getString("label", "PEPHAN");

        if (getActivity() == null) {
            call.reject("Activity unavailable");
            return;
        }

        getActivity().runOnUiThread(() -> {
            try {
                ClipboardManager cm = (ClipboardManager) getActivity().getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm == null) {
                    call.reject("Clipboard unavailable");
                    return;
                }
                cm.setPrimaryClip(ClipData.newPlainText(label, text));
                JSObject ret = new JSObject();
                ret.put("copied", true);
                call.resolve(ret);
            } catch (Exception e) {
                call.reject("Copy failed: " + e.getMessage());
            }
        });
    }

    @PluginMethod
    public void shareText(final PluginCall call) {
        final String text = call.getString("text", "");
        final String title = call.getString("title", "PEPHAN");

        if (getActivity() == null) {
            call.reject("Activity unavailable");
            return;
        }

        getActivity().runOnUiThread(() -> {
            try {
                Intent sendIntent = new Intent(Intent.ACTION_SEND);
                sendIntent.setType("text/plain");
                sendIntent.putExtra(Intent.EXTRA_TEXT, text);
                sendIntent.putExtra(Intent.EXTRA_TITLE, title);
                Intent chooser = Intent.createChooser(sendIntent, title);
                getActivity().startActivity(chooser);
                call.resolve();
            } catch (Exception e) {
                call.reject("Share failed: " + e.getMessage());
            }
        });
    }

    @PluginMethod
    public void saveFile(final PluginCall call) {
        final String fileName = call.getString("fileName", "pephan-backup.json");
        final String content = call.getString("content", "");
        final String mimeType = call.getString("mimeType", "application/json");

        if (getActivity() == null) {
            call.reject("Activity unavailable");
            return;
        }

        try {
            pendingSaveBytes = content.getBytes(StandardCharsets.UTF_8);
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType(mimeType);
            intent.putExtra(Intent.EXTRA_TITLE, fileName);
            startActivityForResult(call, intent, "handleSaveDocumentResult");
        } catch (Exception e) {
            pendingSaveBytes = null;
            call.reject("Failed to open save picker: " + e.getMessage());
        }
    }

    @PluginMethod
    public void saveImage(final PluginCall call) {
        final String fileName = call.getString("fileName", "pephan-qr.png");
        final String dataUrl = call.getString("dataUrl", "");

        if (getActivity() == null) {
            call.reject("Activity unavailable");
            return;
        }

        if (dataUrl == null || dataUrl.isEmpty()) {
            call.reject("Empty image data");
            return;
        }

        final byte[] bytes;
        final String mimeType;
        try {
            String base64Part = dataUrl;
            String detectedMime = "image/png";
            int commaIdx = dataUrl.indexOf(',');
            if (commaIdx >= 0) {
                String header = dataUrl.substring(0, commaIdx);
                if (header.contains("image/jpeg") || header.contains("image/jpg")) {
                    detectedMime = "image/jpeg";
                }
                base64Part = dataUrl.substring(commaIdx + 1);
            }
            bytes = Base64.decode(base64Part, Base64.DEFAULT);
            mimeType = detectedMime;
        } catch (Exception e) {
            call.reject("Invalid image data: " + e.getMessage());
            return;
        }

        // Android 10+ (API 29+): save directly into Pictures/PEPHAN via MediaStore without storage permissions.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DISPLAY_NAME, fileName);
                values.put(MediaStore.Images.Media.MIME_TYPE, mimeType);
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PEPHAN");
                values.put(MediaStore.Images.Media.IS_PENDING, 1);

                Uri collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
                Uri itemUri = getActivity().getContentResolver().insert(collection, values);
                if (itemUri == null) {
                    call.reject("Could not create image entry");
                    return;
                }

                try (OutputStream out = getActivity().getContentResolver().openOutputStream(itemUri)) {
                    if (out == null) {
                        call.reject("Could not open image output stream");
                        return;
                    }
                    out.write(bytes);
                    out.flush();
                }

                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                getActivity().getContentResolver().update(itemUri, values, null, null);

                JSObject ret = new JSObject();
                ret.put("saved", true);
                ret.put("uri", itemUri.toString());
                call.resolve(ret);
                return;
            } catch (Exception e) {
                // Fall back to document picker below if MediaStore insert fails
            }
        }

        try {
            pendingSaveBytes = bytes;
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType(mimeType);
            intent.putExtra(Intent.EXTRA_TITLE, fileName);
            startActivityForResult(call, intent, "handleSaveDocumentResult");
        } catch (Exception e) {
            pendingSaveBytes = null;
            call.reject("Failed to save image: " + e.getMessage());
        }
    }

    @ActivityCallback
    private void handleSaveDocumentResult(PluginCall call, ActivityResult result) {
        byte[] bytes = pendingSaveBytes;
        pendingSaveBytes = null;

        if (call == null) return;

        if (result == null || result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
            JSObject ret = new JSObject();
            ret.put("saved", false);
            ret.put("canceled", true);
            call.resolve(ret);
            return;
        }

        Uri uri = result.getData().getData();
        if (uri == null || bytes == null || getActivity() == null) {
            call.reject("Save target unavailable");
            return;
        }

        try (OutputStream out = getActivity().getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                call.reject("Could not open destination stream");
                return;
            }
            out.write(bytes);
            out.flush();
            JSObject ret = new JSObject();
            ret.put("saved", true);
            ret.put("uri", uri.toString());
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("Write failed: " + e.getMessage());
        }
    }
}
