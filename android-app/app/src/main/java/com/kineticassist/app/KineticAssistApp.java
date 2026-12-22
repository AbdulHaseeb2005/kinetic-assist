package com.kineticassist.app;

import android.app.Application;
import android.content.Context;

import com.kineticassist.app.api.ApiClient;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;

import java.io.File;

public class KineticAssistApp extends Application {

    private static Context appContext;

    @Override
    public void onCreate() {
        super.onCreate();
        appContext = getApplicationContext();
        ApiClient.init(this);
        initOsmdroid();
    }

    private void initOsmdroid() {
        IConfigurationProvider osm = Configuration.getInstance();
        osm.load(this, getSharedPreferences("osmdroid", Context.MODE_PRIVATE));
        osm.setUserAgentValue(getPackageName() + "/" + BuildConfig.VERSION_NAME);

        File basePath = new File(getCacheDir(), "osmdroid");
        if (!basePath.exists()) {
            basePath.mkdirs();
        }
        osm.setOsmdroidBasePath(basePath);

        File tileCache = new File(basePath, "tiles");
        if (!tileCache.exists()) {
            tileCache.mkdirs();
        }
        osm.setTileFileSystemCacheMaxBytes(200L * 1024 * 1024);
        osm.setTileFileSystemCacheTrimBytes(150L * 1024 * 1024);
    }

    public static Context getAppContext() {
        return appContext;
    }
}
