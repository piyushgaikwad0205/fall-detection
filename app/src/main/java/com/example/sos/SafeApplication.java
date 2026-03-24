package com.example.sos;

import android.app.Application;

public class SafeApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        CloudinaryConfig.init(this);
    }
}
