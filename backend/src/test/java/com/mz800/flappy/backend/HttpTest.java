package com.mz800.flappy.backend;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Calls the server the way the installed apps do. The addresses come from the method names and parameters of
 * SceneService, so renaming those cuts the installed apps off.
 */
public class HttpTest {
    private static final LocalServer server = new LocalServer(0);
    private static final HttpClient client = HttpClient.newHttpClient();

    @BeforeClass
    public static void setUp() throws Exception {
        server.start();
    }

    @AfterClass
    public static void tearDown() throws Exception {
        server.stop();
    }

    @Test
    public void playerIsReturnedSinceItsTime() throws Exception {
        assertEquals(204, post("putPlayer", "{\"id\":\"p1\",\"name\":\"Ježek\"}").statusCode());

        String players = get("playercollection/0");
        assertTrue(players, players.contains("Ježek"));
        assertTrue(players, players.contains("\"p1\""));
    }

    @Test
    public void bestRecordComesFirst() throws Exception {
        assertEquals(204, post("addRecord", record("low", 100)).statusCode());
        assertEquals(204, post("addRecord", record("high", 200)).statusCode());

        String top = get("top/7/10");
        assertTrue(top, top.indexOf("\"high\"") > 0 && top.indexOf("\"high\"") < top.indexOf("\"low\""));
        assertTrue(top, top.matches("(?s).*\"date\"\\s*:\\s*\"\\d{4}-\\d\\d-\\d\\dT.*"));
    }

    private static String record(String playerId, int score) {
        return "{\"id\":\"7" + playerId + "\",\"sceneNo\":7,\"playerId\":\"" + playerId + "\",\"score\":" + score
                + ",\"lives\":3,\"attempts\":1}";
    }

    private static String get(String path) throws IOException, InterruptedException {
        HttpResponse<String> response = client.send(request(path).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(response.body(), 200, response.statusCode());
        return response.body();
    }

    private static HttpResponse<String> post(String path, String json) throws IOException, InterruptedException {
        return client.send(request(path).header("Content-Type", "application/json; charset=utf-8")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(
                URI.create("http://localhost:" + server.getPort() + "/_ah/api/sceneService/v1/" + path));
    }
}
