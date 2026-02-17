package com.iconshot.detonator.microphone;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.os.Build;

import androidx.core.content.ContextCompat;

import com.iconshot.detonator.Detonator;
import com.iconshot.detonator.module.Module;

import java.io.File;
import java.util.UUID;

public class MicrophoneModule extends Module {
    private MediaRecorder mediaRecorder;

    RecordingEndCallback onEndCallback;

    public MicrophoneModule(Detonator detonator) {
        super(detonator);
    }

    @Override
    public void setUp() {
        detonator.setRequestListener("com.iconshot.detonator.microphone::requestPermission", (promise, value, edge) -> {
            boolean hasMicrophonePermission = ContextCompat.checkSelfPermission(
                    detonator.context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED;

            boolean permissionsGranted = hasMicrophonePermission;

            if (permissionsGranted) {
                promise.resolve(true);

                return;
            }

            MicrophoneActivity.permissionResultCallback = granted -> {
                promise.resolve(granted);
            };

            detonator.context.startActivity(new Intent(detonator.context, MicrophoneActivity.class));
        });

        detonator.setRequestListener("com.iconshot.detonator.microphone::startRecording", (promise, value, edge) -> {
            if (mediaRecorder != null) {
                promise.reject("Media is already being recorded.");

                return;
            }

            try {
                mediaRecorder = new MediaRecorder();

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
                } else {
                    mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
                }

                File file = createFile();

                long startMs = System.currentTimeMillis();

                onEndCallback = (error) -> {
                    if (error != null) {
                        promise.reject(error.getMessage());

                        return;
                    }

                    long duration = System.currentTimeMillis() - startMs;

                    String source = "file://" + file.getAbsolutePath();

                    MicrophoneMedia media = new MicrophoneMedia();

                    media.source = source;
                    media.duration = (int) duration;

                    promise.resolve(media);
                };

                mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
                mediaRecorder.setAudioSamplingRate(44100);
                mediaRecorder.setAudioEncodingBitRate(128000);
                mediaRecorder.setOutputFile(file.getAbsolutePath());

                mediaRecorder.prepare();
                mediaRecorder.start();
            } catch (Exception exception) {
                promise.reject(exception.getMessage());

                mediaRecorder = null;
                onEndCallback = null;
            }
        });

        detonator.setRequestListener("com.iconshot.detonator.microphone::stopRecording", (promise, value, edge) -> {
            if (mediaRecorder == null) {
                promise.reject("Media is not being recorded.");

                return;
            }

            promise.resolve();

            try {
                mediaRecorder.stop();

                onEndCallback.onEnd(null);
            } catch (RuntimeException exception) {
                onEndCallback.onEnd(exception);
            } finally {
                mediaRecorder.reset();
                mediaRecorder.release();
            }

            mediaRecorder = null;
            onEndCallback = null;
        });
    }

    private File createFile() {
        File directory = new File(detonator.context.getCacheDir(), "com.iconshot.detonator.microphone");

        String fileName = UUID.randomUUID().toString() + ".m4a";

        if (!directory.exists()) {
            directory.mkdirs();
        }

        return new File(directory, fileName);
    }

    public interface RecordingEndCallback {
        void onEnd(Exception error);
    }

    public static class MicrophoneMedia {
        String source;
        int duration;
    }
}
