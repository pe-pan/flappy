package net.panuska.tlappy;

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
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Client of the score server. The addresses and fields are those of SceneService in the backend module.
 * All methods block until the server answers.
 */
public class ScoreServer {
    private static final String API_URL = BuildConfig.SCORE_SERVER + "/_ah/api/sceneService/v1/";
    private static final int TIMEOUT = 20 * 1000;

    static class Player {
        final String id;
        final String name;
        final long time;

        Player(String id, String name, long time) {
            this.id = id;
            this.name = name;
            this.time = time;
        }
    }

    void addRecord(int sceneNo, BestScore score) throws IOException {
        try {
            post("addRecord", new JSONObject()
                    .put("id", sceneNo + score.getPlayerId())
                    .put("sceneNo", sceneNo)
                    .put("playerId", score.getPlayerId())
                    .put("score", score.getScore())
                    .put("lives", score.getLives())
                    .put("attempts", score.getAttempts()));
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    List<BestScore> top(int sceneNo, int records) throws IOException {
        List<BestScore> scores = new ArrayList<>();
        try {
            JSONArray items = items(get("top/" + sceneNo + "/" + records));
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.getJSONObject(i);
                scores.add(new BestScore(item.getInt("score"), item.getInt("lives"), item.getInt("attempts"),
                        parseDate(item.getString("date")), item.getString("playerId")));
            }
        } catch (JSONException | ParseException e) {
            throw new IOException(e);
        }
        return scores;
    }

    void putPlayer(String id, String name) throws IOException {
        try {
            post("putPlayer", new JSONObject().put("id", id).put("name", name));
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    List<Player> getPlayersSince(long time) throws IOException {
        List<Player> players = new ArrayList<>();
        try {
            JSONArray items = items(get("playercollection/" + time));
            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.getJSONObject(i);
                players.add(new Player(item.getString("id"), item.optString("name"), item.getLong("time")));
            }
        } catch (JSONException e) {
            throw new IOException(e);
        }
        return players;
    }

    //todo for testing only
    void putTestCode(long id, int code) throws IOException {
        try {
            post("putTestCode", new JSONObject().put("id", id).put("code", code));
        } catch (JSONException e) {
            throw new IOException(e);
        }
    }

    //todo for testing only
    int getTestCode(long id) throws IOException {
        return get("testentity/" + id).optInt("code");
    }

    /** The server leaves the list out when it is empty. */
    private static JSONArray items(JSONObject collection) {
        JSONArray items = collection.optJSONArray("items");
        return items == null ? new JSONArray() : items;
    }

    /** SimpleDateFormat on Android 5 and 6 knows neither "Z" nor "+01:00" as a time zone, only "+0100". */
    static long parseDate(String rfc3339) throws ParseException {
        String date = rfc3339.replaceFirst("[Zz]$", "+0000").replaceFirst("([+-]\\d\\d):(\\d\\d)$", "$1$2");
        String pattern = date.contains(".") ? "yyyy-MM-dd'T'HH:mm:ss.SSSZ" : "yyyy-MM-dd'T'HH:mm:ssZ";
        return new SimpleDateFormat(pattern, Locale.US).parse(date).getTime();
    }

    private static JSONObject get(String path) throws IOException {
        return call(path, null);
    }

    private static void post(String path, JSONObject body) throws IOException {
        call(path, body);
    }

    private static JSONObject call(String path, JSONObject body) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(API_URL + path).openConnection();
        try {
            connection.setConnectTimeout(TIMEOUT);
            connection.setReadTimeout(TIMEOUT);
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }
            }
            int status = connection.getResponseCode();
            if (status / 100 != 2) {
                throw new IOException("Score server answered " + status + " to " + path);
            }
            String response = readAll(connection.getInputStream());
            return response.isEmpty() ? new JSONObject() : new JSONObject(response);
        } catch (JSONException e) {
            throw new IOException("Score server sent no JSON to " + path, e);
        } finally {
            connection.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        try (InputStream stream = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int read; (read = stream.read(buffer)) != -1; ) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }
}
