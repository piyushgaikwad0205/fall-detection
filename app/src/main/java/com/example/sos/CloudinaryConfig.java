package com.example.sos;

import android.content.Context;
import com.cloudinary.android.MediaManager;
import java.util.HashMap;
import java.util.Map;

public class CloudinaryConfig {
    // Note: User should replace these with their own credentials from Cloudinary
    // Dashboard
    public static final String CLOUD_NAME = "dgfv4abwk";
    public static final String API_KEY = "443434196719121";
    public static final String API_SECRET = "WpCMj_5U0JomprccoX1p9UvnccU";

    public static void init(Context context) {
        Map config = new HashMap();
        config.put("cloud_name", CLOUD_NAME);
        config.put("api_key", API_KEY);
        config.put("api_secret", API_SECRET);
        config.put("secure", true);

        try {
            MediaManager.init(context, config);
        } catch (IllegalStateException e) {
            // Already initialized
        }
    }
}
