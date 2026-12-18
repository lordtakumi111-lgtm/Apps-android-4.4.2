package com.lite.ytclient;

import androidx.multidex.MultiDexApplication;

import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.localization.Localization;

public class App extends MultiDexApplication {
    @Override
    public void onCreate() {
        super.onCreate();
        Net.installTls();
        NewPipe.init(new HttpDownloader(), new Localization("es", "CO"));
    }
}
