package net.panuska.tlappy.test;

import android.util.Log;

import net.panuska.tlappy.mobile.BuildConfig;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * What the tests need from the score server and the game does not. The step number is offered only by the local
 * score server of the backend module (TestCodeService).
 */
class TestServer {
    private static final String TAG = TestServer.class.getSimpleName();
    private static final String API_URL = BuildConfig.SCORE_SERVER + "/_ah/api/";
    private static final int CODE_ID = 1;

    // Android allows no network calls on the main thread, where the tests run
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    /** Fails on any server but the local one, before a test sends it a player or a score. */
    void putCode(int code) throws IOException {
        await(() -> call("testCodeService/v1/putTestCode", new JSONObject().put("id", CODE_ID).put("code", code)));
    }

    /** Returns -1 when there is no step number yet. */
    int getCode() {
        try {
            return await(() -> call("testCodeService/v1/testentity/" + CODE_ID, null)).optInt("code", -1);
        } catch (IOException e) {
            Log.e(TAG, "Can't get test code", e);
            return -1;
        }
    }

    int countPlayers() throws IOException {
        JSONArray players = await(() -> call("sceneService/v1/playercollection/0", null)).optJSONArray("items");
        return players == null ? 0 : players.length();
    }

    private JSONObject await(Callable<JSONObject> call) throws IOException {
        try {
            return executor.submit(call).get();
        } catch (InterruptedException | ExecutionException e) {
            throw new IOException(e);
        }
    }

    private static JSONObject call(String path, JSONObject body) throws IOException, JSONException {
        HttpURLConnection connection = (HttpURLConnection) new URL(API_URL + path).openConnection();
        try {
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = connection.getResponseCode();
            if (status / 100 != 2) {
                throw new IOException(API_URL + path + " answered " + status);
            }
            try (InputStream in = connection.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                for (int b; (b = in.read()) != -1; ) {
                    out.write(b);
                }
                String response = new String(out.toByteArray(), StandardCharsets.UTF_8);
                return response.isEmpty() ? new JSONObject() : new JSONObject(response);
            }
        } finally {
            connection.disconnect();
        }
    }
}
