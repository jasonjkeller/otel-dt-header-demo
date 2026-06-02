package com.example.otel;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.SpanKind;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import org.apache.hc.client5.http.classic.HttpClient;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.core5.http.io.entity.EntityUtils;

import java.io.IOException;
import java.time.Instant;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/**
 * Demonstrates how to generate OpenTelemetry Spans using the OpenTelemetry Trace API.
 * The New Relic Java agent automatically picks up and exports these Spans to New Relic.
 */
public class TraceAPI {
    private static final OpenTelemetry openTelemetry = GlobalOpenTelemetry.get();

    private static final Tracer tracer = openTelemetry.getTracer("otel-server", "1.0.0");

    public static void createSpanEvents() {
        System.out.println("Called createSpanEvents");
        Span span = tracer.spanBuilder("spanWithEvents").startSpan();
        try (Scope scope = span.makeCurrent()) {
            span
                    .addEvent("event1")
                    .addEvent("event2", Instant.ofEpochSecond(System.nanoTime()))
                    .addEvent("event3", Attributes.builder().put("foo", "bar").build())
                    .addEvent("event4", Attributes.builder().put("bar", "baz").build(), System.nanoTime(), TimeUnit.NANOSECONDS)
                    .addEvent("event5", Attributes.builder().put("baz", "buz").build(), Instant.ofEpochSecond(System.nanoTime()))
                    .addEvent("event6", System.nanoTime(), TimeUnit.NANOSECONDS);
            throw new RuntimeException("Exception in createSpanEventException");
        } catch (Throwable t) {
            span.setStatus(StatusCode.ERROR, "Welp... we've got an error in createSpanEvents");

            span.recordException(t);
            span.recordException(t, Attributes.builder()
                    .put("exception.message", t.getMessage())
                    .put("exception.type", t.getClass().getName())
                    .put("exception.stacktrace", Arrays.toString(t.getStackTrace()))
                    .build());
        } finally {
            span.end();
        }
    }

    public static void createSpanLinks() {
        System.out.println("Called createSpanLinks");
        try {
            SpanContext spanContext = upstreamSpan();
            for (int i = 0; i < 20; i++) {
                downstreamSpan(spanContext, i);
            }
        } catch (InterruptedException ignored) {
        }
    }

    // create an upstream span and return its SpanContext
    private static SpanContext upstreamSpan() throws InterruptedException {
        Span span = tracer.spanBuilder("upstreamSpan").startSpan();
        SpanContext spanContext;
        try (Scope scope = span.makeCurrent()) {
            System.out.println("Called upstreamSpan");
            spanContext = span.getSpanContext();
        } catch (Throwable t) {
            span.recordException(t);
            throw t;
        } finally {
            span.end();
        }
        return spanContext;
    }

    // create a downstream span with a link to the SpanContext of an upstream span
    private static void downstreamSpan(SpanContext spanContext, int iteration) throws InterruptedException {
        Span span = tracer.spanBuilder("downstreamSpan")
                .addLink(spanContext, Attributes.builder().put("iteration", iteration).put("customLinkAttribute", "someValue").build())
                .startSpan();
        try (Scope scope = span.makeCurrent()) {
            System.out.println("Called downstreamSpan");
            span.setStatus(StatusCode.OK, "All is good in the downstreamSpan");
        } catch (Throwable t) {
            span.recordException(t);
            throw t;
        } finally {
            span.end();
        }
    }

    // create span with no span kind
    public static void noSpanKind() {
        Span span = tracer.spanBuilder("noSpanKind").startSpan();
        try (Scope scope = span.makeCurrent()) {
            System.out.println("Called noSpanKind");
        } catch (Throwable t) {
            span.recordException(t);
            throw t;
        } finally {
            span.end();
        }
    }

    // create generic consumer span
    public static void consumerSpanKind() {
        Span span = tracer.spanBuilder("consumerSpanKind").setSpanKind(SpanKind.CONSUMER).startSpan();
        try (Scope scope = span.makeCurrent()) {
            System.out.println("Called consumerSpanKind");
        } catch (Throwable t) {
            span.recordException(t);
            throw t;
        } finally {
            span.end();
        }
    }

    // create generic producer span
    public static void producerSpanKind() {
        Span span = tracer.spanBuilder("producerSpanKind").setSpanKind(SpanKind.PRODUCER).startSpan();
        try (Scope scope = span.makeCurrent()) {
            System.out.println("Called producerSpanKind");
        } catch (Throwable t) {
            span.recordException(t);
            throw t;
        } finally {
            span.end();
        }
    }

    // create generic server span
    public static void startServerSpanKind(SpanContext sc, String nrns) throws IOException {
        OpenTelemetry openTelemetry = GlobalOpenTelemetry.get();
        Tracer tracer = openTelemetry.getTracer("opentelemetry-petclinic", "1.0.0");

        Span span = tracer.spanBuilder("serverSpanKind").setSpanKind(SpanKind.SERVER)
                .setParent(Context.current().with(Span.wrap(sc)))
                .setAttribute("url.path", "/")
                .setAttribute("new_relic_not_sampled", nrns)
                .startSpan();
        try (Scope scope = span.makeCurrent()) {
            System.out.println("Called startServerSpanKind");

            doExternalWithOTelStandaloneInstrumentation();
        } catch (Throwable t) {
            span.recordException(t);
            throw t;
        } finally {
            span.end();
        }
    }

    public static void doExternalWithOTelStandaloneInstrumentation() throws IOException {
        // makes an external call
        ApacheHttpClientConfiguration apacheHttpClientConfiguration = new ApacheHttpClientConfiguration(openTelemetry);

        HttpClient httpClient = apacheHttpClientConfiguration.newHttpClient();

        HttpGet httpGet = new HttpGet("http://localhost:8080/goodbye");
        String responseBody = httpClient.execute(httpGet, response -> EntityUtils.toString(response.getEntity()));

        System.out.println(responseBody);
    }

    // create generic client span
    public static void clientSpanKind() {
        Span span = tracer.spanBuilder("clientSpanKind").setSpanKind(SpanKind.CLIENT).startSpan();
        try (Scope scope = span.makeCurrent()) {
            System.out.println("Called clientSpanKind");
        } catch (Throwable t) {
            span.recordException(t);
            throw t;
        } finally {
            span.end();
        }
    }

    // create DB client span
    public static void dbClientSpanKind() {
        Span span = tracer.spanBuilder("owners select").setSpanKind(SpanKind.CLIENT)
                .setAttribute("db.system", "mysql")
                .setAttribute("db.operation", "select")
                .setAttribute("db.sql.table", "owners")
                .setAttribute("db.statement", "SELECT * FROM owners WHERE id = 4566661792").startSpan();
        try (Scope scope = span.makeCurrent()) {
            System.out.println("Called dbClientSpanKind");
        } catch (Throwable t) {
            span.recordException(t);
            throw t;
        } finally {
            span.end();
        }
    }

    // create external client span
    public static void externalClientSpanKind() {
        Span span = tracer.spanBuilder("goodbye").setSpanKind(SpanKind.CLIENT)
                .setAttribute("server.address", "http://localhost:8080")
                .setAttribute("url.full", "http://localhost:8080/goodbye")
                .setAttribute("server.port", 8080)
                .setAttribute("http.request.method", "GET")
                .startSpan();
        try (Scope scope = span.makeCurrent()) {
            System.out.println("Called externalClientSpanKind");
        } catch (Throwable t) {
            span.recordException(t);
            throw t;
        } finally {
            span.end();
        }
    }
}
