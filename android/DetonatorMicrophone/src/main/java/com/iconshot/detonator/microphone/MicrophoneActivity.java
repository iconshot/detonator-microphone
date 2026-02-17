package com.iconshot.detonator.microphone;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;

import java.util.function.Consumer;

public class MicrophoneActivity extends Activity {
    public static Consumer<Boolean> permissionResultCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.RECORD_AUDIO},
                100
        );
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        boolean hasGrantedMicrophonePermission = grantResults[0] == PackageManager.PERMISSION_GRANTED;

        boolean permissionsGranted = hasGrantedMicrophonePermission;

        if (permissionResultCallback != null) {
            permissionResultCallback.accept(permissionsGranted);
        }

        finish();
    }
}