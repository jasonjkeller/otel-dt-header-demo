package com.example.otel;

import com.sun.net.httpserver.HttpServer;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.sdk.autoconfigure.AutoConfiguredOpenTelemetrySdk;

import java.net.InetSocketAddress;

public class Main {

    public static void main(String[] args) throws Exception {
        OpenTelemetry openTelemetry =
                AutoConfiguredOpenTelemetrySdk.initialize().getOpenTelemetrySdk();

        HttpServer server = HttpServer.create(new InetSocketAddress(8081), 0);
        server.createContext("/", new TraceHeaderHandler(openTelemetry));
        server.setExecutor(null);
        server.start();

        System.out.println("otel-server listening on http://localhost:8081/");
    }
}
