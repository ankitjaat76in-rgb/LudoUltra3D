package com.ludoultra3d.game;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(LocalAudioPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
