package com.dashboard.testsupport;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * A throwaway HTTP server on a random port, so the upstream-client tests exercise
 * the real {@code RestClient} — headers, request bodies, the 401 path — rather
 * than a mock of it. Responses are queued per path and recorded on the way in.
 *
 * <p>Shared by the IGDB and TMDB client tests. The JDK's built-in server keeps
 * this dependency-free; the alternative, {@code MockRestServiceServer}, would
 * mean injecting a builder into the production classes purely for testability.
 */
public final class StubHttpServer implements AutoCloseable {

    /**
     * One received request, kept so tests can assert on what was sent.
     *
     * @param query the raw query string, so a test can check parameters like
     *              {@code page} that never appear in the path or the body
     */
    public record Received(String method, String path, String query, String body,
                           String authorization, String clientId) {}

    private final HttpServer server;
    private final List<Received> received = new ArrayList<>();
    private final java.util.Map<String, Queue<Response>> responses = new java.util.HashMap<>();

    private record Response(int status, String body) {}

    public StubHttpServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String body;
            try (InputStream in = exchange.getRequestBody()) {
                body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            synchronized (received) {
                received.add(new Received(
                        exchange.getRequestMethod(), path,
                        exchange.getRequestURI().getQuery() == null
                                ? "" : exchange.getRequestURI().getQuery(),
                        body,
                        exchange.getRequestHeaders().getFirst("Authorization"),
                        exchange.getRequestHeaders().getFirst("Client-ID")));
            }
            Response response;
            synchronized (responses) {
                Queue<Response> queue = responses.get(path);
                response = queue == null || queue.isEmpty()
                        ? new Response(404, "{}")
                        // The last queued response repeats, so a test only
                        // enqueues the responses whose order it cares about.
                        : (queue.size() == 1 ? queue.peek() : queue.poll());
            }
            byte[] out = response.body().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(response.status(), out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.start();
    }

    /** Queues one response for a path; the final one queued repeats forever. */
    public void enqueue(String path, int status, String body) {
        synchronized (responses) {
            responses.computeIfAbsent(path, k -> new ConcurrentLinkedQueue<>())
                    .add(new Response(status, body));
        }
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public List<Received> received() {
        synchronized (received) {
            return List.copyOf(received);
        }
    }

    public List<Received> receivedFor(String path) {
        return received().stream().filter(r -> r.path().equals(path)).toList();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
