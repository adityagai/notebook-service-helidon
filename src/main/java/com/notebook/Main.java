package com.notebook;

import com.notebook.db.NotebookDAO;
import io.helidon.health.HealthSupport;
import io.helidon.health.checks.HealthChecks;
import io.helidon.media.jackson.JacksonSupport;
import io.helidon.webserver.Routing;
import io.helidon.webserver.WebServer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class Main {

    public static void main(String[] args) {
        NotebookDAO dao = new NotebookDAO();

        HealthSupport health = HealthSupport.builder()
                .addLiveness(() -> org.eclipse.microprofile.health.HealthCheckResponse
                        .named("database")
                        .status(dao.isHealthy())
                        .build())
                .addLiveness(HealthChecks.healthChecks())
                .build();

        Routing routing = Routing.builder()
                .register(health)
                .register("/api/notebooks", new NotebookService(dao))
                .build();

        int workers = Runtime.getRuntime().availableProcessors() * 2;

        WebServer server = WebServer.builder()
                .port(7080)
                .workersCount(workers)
                .routing(routing)
                .addMediaSupport(JacksonSupport.create())
                .build();

        server.start().thenAccept(ws -> {
            System.out.println("Helidon SE server started on http://localhost:" + ws.port()
                    + " (workers=" + workers + ")");
            new Thread(() -> warmup(ws.port())).start();
            ws.whenShutdown().thenRun(() -> {
                dao.close();
                System.out.println("Server stopped.");
            });
        }).exceptionally(t -> {
            System.err.println("Startup failed: " + t.getMessage());
            t.printStackTrace();
            return null;
        });
    }

    private static void warmup(int port) {
        try {
            HttpClient client = HttpClient.newHttpClient();
            String base = "http://localhost:" + port + "/api/notebooks";

            // Create a warmup entry
            HttpRequest post = HttpRequest.newBuilder()
                    .uri(URI.create(base))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"title\":\"warmup\",\"description\":\"warmup\"}"))
                    .build();
            client.send(post, HttpResponse.BodyHandlers.ofString());

            // Fire 200 warmup GET requests to trigger JIT compilation
            HttpRequest get = HttpRequest.newBuilder().uri(URI.create(base)).build();
            for (int i = 0; i < 200; i++) {
                client.send(get, HttpResponse.BodyHandlers.ofString());
            }

            // Delete the warmup entry
            HttpRequest delete = HttpRequest.newBuilder()
                    .uri(URI.create(base + "/1"))
                    .DELETE()
                    .build();
            client.send(delete, HttpResponse.BodyHandlers.ofString());

            System.out.println("Warmup complete (200 requests)");
        } catch (Exception e) {
            System.err.println("Warmup failed: " + e.getMessage());
        }
    }
}
