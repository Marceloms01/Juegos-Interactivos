package com.example.myapplication.network;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.myapplication.data.AppDatabase;
import com.example.myapplication.data.GameDao;
import com.example.myapplication.data.GameEntity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class SyncWorker extends Worker {
    public static final String PREFS_NAME = "sync_config";
    public static final String KEY_SYNC_URL = "sync_url";
    private static final String DEFAULT_SYNC_URL = "http://10.0.2.2:8080/api/simon/sync";

    public SyncWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        GameDao dao = db.gameDao();
        List<GameEntity> pending = dao.getPendingSync();
        if (pending.isEmpty()) {
            return Result.success();
        }

        boolean uploaded = uploadBatch(pending);
        if (!uploaded) {
            return Result.retry();
        }

        List<Integer> ids = new ArrayList<>();
        for (GameEntity entity : pending) {
            ids.add(entity.id);
        }
        dao.markAsSynced(ids);
        return Result.success();
    }

    private boolean uploadBatch(List<GameEntity> pending) {
        HttpURLConnection connection = null;
        try {
            SharedPreferences prefs = getApplicationContext()
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String urlValue = prefs.getString(KEY_SYNC_URL, DEFAULT_SYNC_URL);

            JSONArray array = new JSONArray();
            for (GameEntity entity : pending) {
                JSONObject item = new JSONObject();
                item.put("id", entity.id);
                item.put("playedAtMs", entity.playedAtMs);
                item.put("gameDurationMs", entity.gameDurationMs);
                item.put("patternsHit", entity.patternsHit);
                item.put("patternsMissed", entity.patternsMissed);
                item.put("levelReached", entity.levelReached);
                item.put("expectedColor", entity.expectedColor);
                item.put("pressedColor", entity.pressedColor);
                item.put("gameType", entity.gameType);
                item.put("completed", entity.completed);
                item.put("sessionDetail", entity.sessionDetail);
                item.put("source", entity.source);
                array.put(item);
            }

            JSONObject payload = new JSONObject();
            payload.put("games", array);

            URL url = new URL(urlValue);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("POST");
            connection.setRequestProperty("Content-Type", "application/json");
            connection.setConnectTimeout(10_000);
            connection.setReadTimeout(10_000);
            connection.setDoOutput(true);

            byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body);
            }

            int code = connection.getResponseCode();
            return code >= 200 && code < 300;
        } catch (Exception ex) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
