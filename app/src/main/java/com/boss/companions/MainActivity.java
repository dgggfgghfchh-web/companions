package com.boss.companions;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    WebView web;
    TextToSpeech tts;
    boolean ttsReady = false, listening = false, speaking = false;
    SpeechRecognizer sr;
    final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
        }
        web = new WebView(this);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("file".equals(u.getScheme())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                return true;
            }
        });
        web.addJavascriptInterface(new Bridge(), "Android");
        tts = new TextToSpeech(this, status -> {
            if (status == TextToSpeech.SUCCESS) {
                int r = tts.setLanguage(Locale.forLanguageTag("bn-BD"));
                if (r < TextToSpeech.LANG_AVAILABLE) tts.setLanguage(Locale.forLanguageTag("bn-IN"));
                ttsReady = true;
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override public void onStart(String id) { }
                    @Override public void onDone(String id) { spokenDone(); }
                    @Override public void onError(String id) { spokenDone(); }
                });
            }
        });
        web.loadUrl("file:///android_asset/index.html");
    }

    void js(String code) { runOnUiThread(() -> web.evaluateJavascript(code, null)); }

    void spokenDone() {
        speaking = false;
        js("onSpoken()");
        ui.postDelayed(this::startRec, 600);
    }

    void startRec() {
        if (!listening || speaking) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            js("note('এই ফোনে স্পিচ রিকগনিশন নেই। Google অ্যাপ আপডেট করো।')");
            listening = false;
            return;
        }
        if (sr == null) {
            sr = SpeechRecognizer.createSpeechRecognizer(this);
            sr.setRecognitionListener(new RecognitionListener() {
                @Override public void onResults(Bundle r) {
                    ArrayList<String> l = r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (l != null && !l.isEmpty()) js("heard(" + JSONObject.quote(l.get(0)) + ")");
                    ui.postDelayed(MainActivity.this::startRec, 300);
                }
                @Override public void onError(int e) {
                    if (e == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        listening = false;
                        js("live=false;setLive();note('মাইকের অনুমতি দাও (Settings → Apps → ৫ সঙ্গী → Permissions)')");
                        return;
                    }
                    ui.postDelayed(MainActivity.this::startRec, e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ? 1200 : 400);
                }
                @Override public void onReadyForSpeech(Bundle p) { }
                @Override public void onBeginningOfSpeech() { }
                @Override public void onRmsChanged(float v) { }
                @Override public void onBufferReceived(byte[] b) { }
                @Override public void onEndOfSpeech() { }
                @Override public void onPartialResults(Bundle p) { }
                @Override public void onEvent(int t, Bundle p) { }
            });
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
        sr.startListening(i);
    }

    void stopRec() { if (sr != null) sr.cancel(); }

    class Bridge {
        @JavascriptInterface
        public void speak(String text, double pitch, double rate, String voice) {
            runOnUiThread(() -> {
                if (!ttsReady) { js("onSpoken()"); return; }
                stopRec();
                speaking = true;
                boolean set = false;
                if (voice != null && !voice.isEmpty() && tts.getVoices() != null) {
                    for (android.speech.tts.Voice v : tts.getVoices()) {
                        if (v.getName().equals(voice)) { tts.setVoice(v); set = true; break; }
                    }
                }
                if (!set && tts.setLanguage(Locale.forLanguageTag("bn-BD")) < TextToSpeech.LANG_AVAILABLE) {
                    tts.setLanguage(Locale.forLanguageTag("bn-IN"));
                }
                tts.setPitch((float) pitch);
                tts.setSpeechRate((float) rate);
                String t = text.length() > 3900 ? text.substring(0, 3900) : text;
                tts.speak(t, TextToSpeech.QUEUE_FLUSH, null, "u1");
            });
        }
        @JavascriptInterface
        public String voices() {
            try {
                org.json.JSONArray a = new org.json.JSONArray();
                if (tts != null && ttsReady && tts.getVoices() != null) {
                    for (android.speech.tts.Voice v : tts.getVoices()) {
                        if ("bn".equals(v.getLocale().getLanguage())) {
                            JSONObject o = new JSONObject();
                            o.put("n", v.getName());
                            o.put("l", v.getLocale().toLanguageTag());
                            a.put(o);
                        }
                    }
                }
                return a.toString();
            } catch (Exception e) {
                return "[]";
            }
        }
        @JavascriptInterface
        public void stopSpeak() {
            runOnUiThread(() -> { if (tts != null) tts.stop(); speaking = false; js("onSpoken()"); });
        }
        @JavascriptInterface
        public void listen(boolean on) {
            runOnUiThread(() -> { listening = on; if (on) startRec(); else stopRec(); });
        }
        @JavascriptInterface
        public void ask(String id, String url, String key, String body) {
            new Thread(() -> {
                int code = 0;
                String resp;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestMethod("POST");
                    c.setConnectTimeout(20000);
                    c.setReadTimeout(90000);
                    c.setRequestProperty("content-type", "application/json");
                    c.setRequestProperty("x-goog-api-key", key);
                    c.setDoOutput(true);
                    OutputStream os = c.getOutputStream();
                    os.write(body.getBytes("UTF-8"));
                    os.close();
                    code = c.getResponseCode();
                    InputStream is = code >= 400 ? c.getErrorStream() : c.getInputStream();
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int n;
                    while (is != null && (n = is.read(buf)) > 0) bo.write(buf, 0, n);
                    resp = bo.toString("UTF-8");
                } catch (Exception e) {
                    code = 0;
                    resp = String.valueOf(e);
                }
                js("onAsk(" + JSONObject.quote(id) + "," + code + "," + JSONObject.quote(resp) + ")");
            }).start();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (tts != null) tts.shutdown();
        if (sr != null) sr.destroy();
    }
}
