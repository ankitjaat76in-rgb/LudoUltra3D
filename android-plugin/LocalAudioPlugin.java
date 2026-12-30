package com.ludoultra3d.game;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import com.getcapacitor.FileUtils;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

import java.io.File;
import java.util.Locale;

/**
 * Custom Capacitor Android MediaStore bridge for Ludo Ultra 3D.
 * Automatically scans offline .mp3, .m4a, and .wav audio files from device storage
 * (Music, Download, Audio folders, etc.) using runtime permissions for Android 13+ and <=12.
 */
@CapacitorPlugin(
    name = "LocalAudio",
    permissions = {
        @Permission(
            alias = "mediaAudio",
            strings = { Manifest.permission.READ_MEDIA_AUDIO }
        ),
        @Permission(
            alias = "legacyStorage",
            strings = { Manifest.permission.READ_EXTERNAL_STORAGE }
        )
    }
)
public class LocalAudioPlugin extends Plugin {

    private String requiredAlias() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            ? "mediaAudio"
            : "legacyStorage";
    }

    private boolean hasAudioPermission() {
        return getPermissionState(requiredAlias()) == PermissionState.GRANTED;
    }

    @PluginMethod
    public void requestAudioPermission(PluginCall call) {
        if (hasAudioPermission()) {
            JSObject ret = new JSObject();
            ret.put("granted", true);
            call.resolve(ret);
            return;
        }
        requestPermissionForAlias(requiredAlias(), call, "audioPermissionCallback");
    }

    @PermissionCallback
    private void audioPermissionCallback(PluginCall call) {
        JSObject ret = new JSObject();
        ret.put("granted", hasAudioPermission());
        call.resolve(ret);
    }

    @PluginMethod
    public void scanAudioFiles(PluginCall call) {
        if (!hasAudioPermission()) {
            call.reject("Audio storage permission not granted");
            return;
        }

        JSArray files = new JSArray();
        ContentResolver resolver = getContext().getContentResolver();
        Uri collection = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
            ? MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            : MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;

        String[] projection = new String[] {
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.SIZE
        };

        String selection = MediaStore.Audio.Media.DURATION + " > 5000";
        String sortOrder = MediaStore.Audio.Media.TITLE + " COLLATE NOCASE ASC";

        String localBaseUrl = getBridge().getLocalUrl();

        try (Cursor cursor = resolver.query(collection, projection, selection, null, sortOrder)) {
            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int titleCol = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE);
                int nameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME);
                int artistCol = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST);
                int albumCol = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM);
                int durCol = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION);
                int dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA);
                int sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idCol);
                    String displayName = nameCol >= 0 ? cursor.getString(nameCol) : "";
                    String dataPath = dataCol >= 0 ? cursor.getString(dataCol) : "";

                    String check = (displayName != null ? displayName : "") + " " + (dataPath != null ? dataPath : "");
                    String lower = check.toLowerCase(Locale.ROOT);
                    if (!(lower.contains(".mp3") || lower.contains(".m4a") || lower.contains(".wav") || lower.contains(".aac") || lower.contains(".ogg"))) {
                        continue;
                    }

                    String title = titleCol >= 0 ? cursor.getString(titleCol) : null;
                    if (title == null || title.trim().isEmpty()) {
                        title = displayName != null
                            ? displayName.replaceAll("\\.(?i)(mp3|m4a|wav|aac|ogg)$", "")
                            : "Track " + id;
                    }
                    String artist = artistCol >= 0 ? cursor.getString(artistCol) : "";
                    if (artist == null || artist.equals("<unknown>")) artist = "";
                    String album = albumCol >= 0 ? cursor.getString(albumCol) : "";
                    long durationMs = durCol >= 0 ? cursor.getLong(durCol) : 0;
                    long size = sizeCol >= 0 ? cursor.getLong(sizeCol) : 0;

                    String folder = "Device Audio";
                    if (dataPath != null && !dataPath.isEmpty()) {
                        File f = new File(dataPath);
                        File parent = f.getParentFile();
                        if (parent != null) folder = parent.getName();
                    }

                    Uri contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id);
                    String portableContentUrl = FileUtils.getPortablePath(getContext(), localBaseUrl, contentUri);
                    String portableFileUrl = (dataPath != null && !dataPath.isEmpty())
                        ? FileUtils.getPortablePath(getContext(), localBaseUrl, Uri.fromFile(new File(dataPath)))
                        : portableContentUrl;

                    JSObject item = new JSObject();
                    item.put("id", String.valueOf(id));
                    item.put("title", title);
                    item.put("artist", artist.isEmpty() ? folder : artist);
                    item.put("album", album != null ? album : "");
                    item.put("folder", folder);
                    item.put("duration", durationMs / 1000.0);
                    item.put("size", size);
                    item.put("uri", contentUri.toString());
                    item.put("url", portableContentUrl);
                    item.put("fileUrl", portableFileUrl);
                    files.put(item);
                }
            }

            JSObject ret = new JSObject();
            ret.put("files", files);
            ret.put("count", files.length());
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("Failed to scan local audio: " + e.getMessage());
        }
    }
}
