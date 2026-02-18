package com.notebook;

import com.notebook.db.NotebookDAO;
import io.helidon.health.HealthSupport;
import io.helidon.health.checks.HealthChecks;
import io.helidon.media.jackson.JacksonSupport;
import io.helidon.webserver.Routing;
import io.helidon.webserver.WebServer;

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

        WebServer server = WebServer.builder()
                .port(7080)
                .routing(routing)
                .addMediaSupport(JacksonSupport.create())
                .build();

        server.start().thenAccept(ws -> {
            System.out.println("Helidon SE server started on http://localhost:" + ws.port());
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
}
