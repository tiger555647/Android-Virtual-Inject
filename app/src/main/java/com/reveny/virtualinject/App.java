package com.reveny.virtualinject;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.vcore.BlackBoxCore;
import com.vcore.app.configuration.ClientConfiguration;

public class App extends Application {
    private static App instance = null;
    private SharedPreferences pref;
    public static SharedPreferences getPreferences() {
        return instance.pref;
    }

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
                final java.io.File crashFile = new java.io.File(base.getFilesDir(), "last_crash.txt");
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try (java.io.PrintWriter out = new java.io.PrintWriter(crashFile)) {
                out.println(android.util.Log.getStackTraceString(error));
            } catch (Exception ignored) { }
            if (previous != null) previous.uncaughtException(thread, error);
        });
        try {
            BlackBoxCore.get().doAttachBaseContext(base, new ClientConfiguration() {
                @Override
                public String getHostPackageName() {
                    return base.getPackageName();
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        pref = PreferenceManager.getDefaultSharedPreferences(this);
        BlackBoxCore.get().doCreate();
    }
}
