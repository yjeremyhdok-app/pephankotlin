package com.yjorimhdok.pephan;

import android.media.AudioAttributes;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@CapacitorPlugin(name = "NativeTTS")
public class NativeTtsPlugin extends Plugin implements TextToSpeech.OnInitListener {

    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private volatile boolean initFailed = false;
    private final Map<String, PluginCall> pendingCalls = new ConcurrentHashMap<>();

    private String waitingText = null;
    private float waitingRate = 1.0f;
    private String waitingUtteranceId = null;
    private PluginCall waitingCall = null;

    @Override
    public void load() {
        super.load();
        tts = new TextToSpeech(getContext(), this);
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS && tts != null) {
            try {
                AudioAttributes attrs = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build();
                tts.setAudioAttributes(attrs);
            } catch (Exception ignored) {}

            int langResult = tts.setLanguage(Locale.forLanguageTag("vi-VN"));
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                try {
                    tts.setLanguage(Locale.getDefault());
                } catch (Exception ignored) {}
            }

            tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override
                public void onStart(String utteranceId) {}

                @Override
                public void onDone(String utteranceId) {
                    resolveCall(utteranceId);
                }

                @Override
                @Deprecated
                public void onError(String utteranceId) {
                    resolveCall(utteranceId);
                }

                @Override
                public void onError(String utteranceId, int errorCode) {
                    resolveCall(utteranceId);
                }

                @Override
                public void onStop(String utteranceId, boolean interrupted) {
                    resolveCall(utteranceId);
                }
            });

            ttsReady = true;
            initFailed = false;

            String text;
            float rate;
            String uttId;
            PluginCall call;
            synchronized (this) {
                text = waitingText;
                rate = waitingRate;
                uttId = waitingUtteranceId;
                call = waitingCall;
                waitingText = null;
                waitingUtteranceId = null;
                waitingCall = null;
            }
            if (text != null && uttId != null && call != null) {
                speakInternal(text, rate, uttId, call);
            }
        } else {
            ttsReady = false;
            initFailed = true;
            PluginCall call;
            synchronized (this) {
                call = waitingCall;
                waitingText = null;
                waitingUtteranceId = null;
                waitingCall = null;
            }
            if (call != null) {
                call.resolve();
            }
            resolveAllPending();
        }
    }

    private void resolveCall(String utteranceId) {
        if (utteranceId == null) return;
        PluginCall call = pendingCalls.remove(utteranceId);
        if (call != null) {
            call.resolve();
        }
    }

    private void resolveAllPending() {
        List<PluginCall> calls = new ArrayList<>(pendingCalls.values());
        pendingCalls.clear();
        for (PluginCall call : calls) {
            try {
                call.resolve();
            } catch (Exception ignored) {}
        }
    }

    private void speakInternal(String text, float rate, String utteranceId, PluginCall call) {
        if (tts == null || !ttsReady) {
            call.resolve();
            return;
        }
        resolveAllPending();
        float clampedRate = Math.max(0.5f, Math.min(2.0f, rate));
        pendingCalls.put(utteranceId, call);
        try {
            tts.setSpeechRate(clampedRate);
            int res = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId);
            if (res == TextToSpeech.ERROR) {
                resolveCall(utteranceId);
            }
        } catch (Exception e) {
            resolveCall(utteranceId);
        }
    }

    @PluginMethod
    public void speak(PluginCall call) {
        String text = call.getString("text", "");
        Float rateObj = call.getFloat("rate", 1.0f);
        float rate = rateObj != null ? rateObj : 1.0f;
        String utteranceId = call.getString("utteranceId", "utt_" + System.nanoTime());

        if (text == null || text.trim().isEmpty() || initFailed) {
            call.resolve();
            return;
        }

        if (!ttsReady) {
            PluginCall prev;
            synchronized (this) {
                prev = waitingCall;
                waitingText = text;
                waitingRate = rate;
                waitingUtteranceId = utteranceId;
                waitingCall = call;
            }
            if (prev != null) {
                prev.resolve();
            }
            return;
        }

        speakInternal(text, rate, utteranceId, call);
    }

    @PluginMethod
    public void stop(PluginCall call) {
        PluginCall prev;
        synchronized (this) {
            prev = waitingCall;
            waitingText = null;
            waitingUtteranceId = null;
            waitingCall = null;
        }
        if (prev != null) {
            prev.resolve();
        }
        if (tts != null) {
            try {
                tts.stop();
            } catch (Exception ignored) {}
        }
        resolveAllPending();
        call.resolve();
    }

    @Override
    protected void handleOnDestroy() {
        resolveAllPending();
        PluginCall prev;
        synchronized (this) {
            prev = waitingCall;
            waitingText = null;
            waitingUtteranceId = null;
            waitingCall = null;
        }
        if (prev != null) {
            prev.resolve();
        }
        if (tts != null) {
            try {
                tts.stop();
                tts.shutdown();
            } catch (Exception ignored) {}
            tts = null;
            ttsReady = false;
        }
        super.handleOnDestroy();
    }
}
