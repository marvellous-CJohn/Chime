package com.duration.alarm;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public final class XunfeiIatClient {
    public interface Callback {
        void onReady();
        void onText(String text);
        void onError(String message);
        void onDone();
    }

    private static final String HOST = "iat-api.xfyun.cn";
    private static final String PATH = "/v2/iat";
    private static final String URL = "wss://" + HOST + PATH;
    private static final int SAMPLE_RATE = 16000;
    private static final int FRAME_SIZE = 1280;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .build();
    private final Callback callback;

    private WebSocket webSocket;
    private AudioRecord recorder;
    private Thread recordThread;
    private volatile boolean recording;
    private boolean firstFrame = true;
    private boolean done;

    public XunfeiIatClient(Callback callback) {
        this.callback = callback;
    }

    public void start() {
        try {
            Request request = new Request.Builder().url(authUrl()).build();
            webSocket = httpClient.newWebSocket(request, new WebSocketListener() {
                @Override
                public void onOpen(WebSocket webSocket, Response response) {
                    mainHandler.post(callback::onReady);
                    startRecording();
                }

                @Override
                public void onMessage(WebSocket webSocket, String text) {
                    handleMessage(text);
                }

                @Override
                public void onFailure(WebSocket webSocket, Throwable t, Response response) {
                    releaseRecorder();
                    String detail = response == null ? "" : " HTTP " + response.code();
                    mainHandler.post(() -> callback.onError("讯飞连接失败：" + t.getMessage() + detail));
                }

                @Override
                public void onClosed(WebSocket webSocket, int code, String reason) {
                    if (!done) {
                        done = true;
                        mainHandler.post(callback::onDone);
                    }
                }
            });
        } catch (Exception e) {
            mainHandler.post(() -> callback.onError("讯飞鉴权失败：" + e.getMessage()));
        }
    }

    public void finish() {
        recording = false;
        releaseRecorder();
        if (webSocket != null) {
            sendLastFrame();
        }
    }

    public void cancel() {
        recording = false;
        releaseRecorder();
        if (webSocket != null) {
            webSocket.close(1000, "cancel");
            webSocket = null;
        }
    }

    private void startRecording() {
        int minBuffer = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
        );
        int bufferSize = Math.max(minBuffer, FRAME_SIZE * 4);
        recorder = new AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
        );
        firstFrame = true;
        recording = true;
        done = false;
        recorder.startRecording();
        recordThread = new Thread(() -> {
            byte[] buffer = new byte[FRAME_SIZE];
            while (recording && recorder != null) {
                int read = recorder.read(buffer, 0, buffer.length);
                if (read > 0 && webSocket != null) {
                    sendAudio(buffer, read, firstFrame ? 0 : 1);
                    firstFrame = false;
                }
                try {
                    Thread.sleep(40);
                } catch (InterruptedException ignored) {
                }
            }
        });
        recordThread.start();
    }

    private void sendAudio(byte[] audio, int length, int status) {
        try {
            JSONObject root = new JSONObject();
            if (status == 0) {
                root.put("common", new JSONObject().put("app_id", XunfeiConfig.APP_ID));
                root.put("business", new JSONObject()
                        .put("language", "zh_cn")
                        .put("domain", "iat")
                        .put("accent", "mandarin")
                        .put("eos", 5000)
                        .put("ptt", 1)
                        .put("nunum", 1));
            }
            byte[] frame = new byte[length];
            System.arraycopy(audio, 0, frame, 0, length);
            root.put("data", new JSONObject()
                    .put("status", status)
                    .put("format", "audio/L16;rate=16000")
                    .put("encoding", "raw")
                    .put("audio", Base64.encodeToString(frame, Base64.NO_WRAP)));
            if (webSocket != null) webSocket.send(root.toString());
        } catch (JSONException ignored) {
        }
    }

    private void sendLastFrame() {
        try {
            JSONObject root = new JSONObject();
            root.put("data", new JSONObject()
                    .put("status", 2)
                    .put("format", "audio/L16;rate=16000")
                    .put("encoding", "raw")
                    .put("audio", ""));
            if (webSocket != null) webSocket.send(root.toString());
        } catch (JSONException ignored) {
        }
    }

    private void handleMessage(String message) {
        try {
            JSONObject root = new JSONObject(message);
            int code = root.optInt("code", -1);
            if (code != 0) {
                String error = root.optString("message", "未知错误");
                String sid = root.optString("sid", "");
                mainHandler.post(() -> callback.onError("讯飞识别错误：" + code + " " + error + (sid.isEmpty() ? "" : " sid=" + sid)));
                closeSocket();
                return;
            }
            JSONObject data = root.optJSONObject("data");
            if (data == null) return;
            JSONObject result = data.optJSONObject("result");
            String text = parseWords(result);
            if (!text.isEmpty()) {
                mainHandler.post(() -> callback.onText(text));
            }
            if (data.optInt("status", 0) == 2) {
                closeSocket();
                if (!done) {
                    done = true;
                    mainHandler.post(callback::onDone);
                }
            }
        } catch (JSONException e) {
            mainHandler.post(() -> callback.onError("识别结果解析失败"));
        }
    }

    private void releaseRecorder() {
        if (recorder != null) {
            try {
                recorder.stop();
            } catch (IllegalStateException ignored) {
            }
            recorder.release();
            recorder = null;
        }
    }

    private void closeSocket() {
        if (webSocket != null) {
            WebSocket socket = webSocket;
            webSocket = null;
            socket.close(1000, "done");
        }
    }

    private String parseWords(JSONObject result) throws JSONException {
        if (result == null) return "";
        StringBuilder builder = new StringBuilder();
        JSONArray ws = result.optJSONArray("ws");
        if (ws == null) return "";
        for (int i = 0; i < ws.length(); i++) {
            JSONObject item = ws.getJSONObject(i);
            JSONArray cw = item.optJSONArray("cw");
            if (cw != null && cw.length() > 0) {
                builder.append(cw.getJSONObject(0).optString("w", ""));
            }
        }
        return builder.toString();
    }

    private String authUrl() throws Exception {
        String date = rfc1123Date();
        String signatureOrigin = "host: " + HOST + "\n"
                + "date: " + date + "\n"
                + "GET " + PATH + " HTTP/1.1";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(XunfeiConfig.API_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = Base64.encodeToString(mac.doFinal(signatureOrigin.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
        String authorizationOrigin = "api_key=\"" + XunfeiConfig.API_KEY
                + "\", algorithm=\"hmac-sha256\", headers=\"host date request-line\", signature=\"" + signature + "\"";
        String authorization = Base64.encodeToString(authorizationOrigin.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
        return URL
                + "?authorization=" + urlEncode(authorization)
                + "&date=" + urlEncode(date)
                + "&host=" + urlEncode(HOST);
    }

    private String rfc1123Date() {
        SimpleDateFormat format = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss z", Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("GMT"));
        return format.format(new Date());
    }

    private String urlEncode(String value) throws IOException {
        return URLEncoder.encode(value, "UTF-8");
    }
}
