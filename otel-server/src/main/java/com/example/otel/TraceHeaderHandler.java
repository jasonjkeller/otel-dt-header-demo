package com.example.otel;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.propagation.TextMapGetter;
import io.opentelemetry.context.propagation.TextMapPropagator;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

public class TraceHeaderHandler implements HttpHandler {

    private static final TextMapGetter<HttpExchange> GETTER = new TextMapGetter<>() {
        @Override
        public Iterable<String> keys(HttpExchange exchange) {
            return exchange.getRequestHeaders().keySet();
        }

        @Override
        public String get(HttpExchange exchange, String key) {
            if (exchange == null) {
                return null;
            }
            List<String> values = exchange.getRequestHeaders().get(key);
            return (values == null || values.isEmpty()) ? null : values.get(0);
        }
    };

    private final TextMapPropagator propagator;

    public TraceHeaderHandler(OpenTelemetry openTelemetry) {
        this.propagator = openTelemetry.getPropagators().getTextMapPropagator();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String traceparent = exchange.getRequestHeaders().getFirst("traceparent");
        String tracestate = exchange.getRequestHeaders().getFirst("tracestate");
        String nrns = exchange.getRequestHeaders().getFirst("nrns");

        Context extracted = propagator.extract(Context.root(), exchange, GETTER);
        Span span = Span.fromContext(extracted);
        SpanContext sc = span.getSpanContext();

        // this triggers NR hybrid agent instrumentation
        TraceAPI.startServerSpanKind(sc, nrns);
//        TraceAPI.externalClientSpanKind();

        System.out.println("---- inbound request ----");
        System.out.println("traceparent: " + traceparent);
        System.out.println("tracestate : " + tracestate);
        System.out.println("nrns : " + nrns);

        System.out.println("extracted  : valid=" + sc.isValid()
                + " traceId=" + sc.getTraceId()
                + " spanId=" + sc.getSpanId()
                + " sampled=" + sc.isSampled());

        byte[] body = ("ok traceId=" + sc.getTraceId() + "\n").getBytes();
        exchange.getResponseHeaders().add("Content-Type", "text/plain");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }
}
