package com.example.sos;

import android.content.Context;
import android.util.Log;
import com.cloudinary.android.MediaManager;
import com.cloudinary.android.callback.ErrorInfo;
import com.cloudinary.android.callback.UploadCallback;
import java.util.Map;

public class CloudinaryHelper {
    private static final String TAG = "CloudinaryHelper";

    public interface UploadListener {
        void onSuccess(String url, String publicId);

        void onError(String error);

        void onProgress(long bytes, long totalBytes);
    }

    public static void uploadImage(String filePath, String folder, UploadListener listener) {
        uploadFile(filePath, folder, "image", listener);
    }

    public static void uploadVideo(String filePath, String folder, UploadListener listener) {
        uploadFile(filePath, folder, "video", listener);
    }

    public static void uploadAudio(String filePath, String folder, UploadListener listener) {
        uploadFile(filePath, folder, "video", listener); // Video type is used for audio in Cloudinary
    }

    public static void uploadFile(String filePath, String folder, String resourceType, UploadListener listener) {
        if (filePath == null || filePath.isEmpty()) {
            listener.onError("Invalid file path");
            return;
        }

        MediaManager.get().upload(filePath)
                .option("folder", folder)
                .option("resource_type", resourceType)
                .callback(new UploadCallback() {
                    @Override
                    public void onStart(String requestId) {
                        Log.d(TAG, "Upload Start: " + requestId);
                    }

                    @Override
                    public void onProgress(String requestId, long bytes, long totalBytes) {
                        listener.onProgress(bytes, totalBytes);
                    }

                    @Override
                    public void onSuccess(String requestId, Map resultData) {
                        String url = (String) resultData.get("secure_url");
                        String publicId = (String) resultData.get("public_id");
                        Log.d(TAG, "Upload Success! URL: " + url);
                        listener.onSuccess(url, publicId);
                    }

                    @Override
                    public void onError(String requestId, ErrorInfo error) {
                        Log.e(TAG, "Upload Error: " + error.getDescription());
                        listener.onError(error.getDescription());
                    }

                    @Override
                    public void onReschedule(String requestId, ErrorInfo error) {
                        Log.w(TAG, "Upload Rescheduled: " + error.getDescription());
                    }
                }).dispatch();
    }
}
