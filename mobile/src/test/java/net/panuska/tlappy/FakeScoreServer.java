package net.panuska.tlappy;

import org.junit.rules.ExternalResource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Answers in place of the score server. The game has the address of the live one built in, so while this class is
 * loaded, no test can open an HTTP connection.
 */
class FakeScoreServer extends ExternalResource {
    static final String API = net.panuska.tlappy.mobile.BuildConfig.SCORE_SERVER + "/_ah/api/sceneService/v1/";
    private static volatile FakeScoreServer current;

    static {
        URL.setURLStreamHandlerFactory(protocol -> !protocol.startsWith("http") ? null : new URLStreamHandler() {
            @Override
            protected URLConnection openConnection(URL url) throws IOException {
                if (current == null) {
                    throw new IOException("No test is running");
                }
                return current.new Connection(url);
            }
        });
    }

    /** Requests as "GET address" or "POST address body", in the order they came. */
    final BlockingQueue<String> requests = new LinkedBlockingQueue<>();
    private final Map<String, String> answers = new HashMap<>();
    private volatile int status = 200;

    @Override
    protected void before() {
        current = this;
    }

    @Override
    protected void after() {
        current = null;
    }

    /** Requests to other addresses are answered with an empty object, like the server does for an empty list. */
    void answer(String path, String json) {
        answers.put(API + path, json);
    }

    void answerWithStatus(int status) {
        this.status = status;
    }

    /** Waits for the next request, as the game sends them in a thread of its own. */
    String nextRequest() throws InterruptedException {
        String request = requests.poll(10, TimeUnit.SECONDS);
        if (request == null) {
            throw new AssertionError("The game has sent nothing");
        }
        return request;
    }

    List<String> allRequests() {
        return List.copyOf(requests);
    }

    private class Connection extends HttpURLConnection {
        private final ByteArrayOutputStream body = new ByteArrayOutputStream();

        Connection(URL url) {
            super(url);
        }

        @Override
        public OutputStream getOutputStream() {
            return body;
        }

        @Override
        public int getResponseCode() {
            int answer = status; // a test may change it as soon as it sees the request
            requests.add(getDoOutput()
                    ? "POST " + url + " " + new String(body.toByteArray(), StandardCharsets.UTF_8)
                    : "GET " + url);
            return answer;
        }

        @Override
        public InputStream getInputStream() {
            String answer = answers.getOrDefault(url.toString(), "{}");
            return new ByteArrayInputStream(answer.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public void connect() {
        }

        @Override
        public void disconnect() {
        }

        @Override
        public boolean usingProxy() {
            return false;
        }
    }
}
