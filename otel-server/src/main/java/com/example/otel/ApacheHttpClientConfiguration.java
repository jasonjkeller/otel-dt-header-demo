package com.example.otel;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.apachehttpclient.v5_2.ApacheHttpClientTelemetry;
import org.apache.hc.client5.http.classic.HttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;

public class ApacheHttpClientConfiguration {

    private OpenTelemetry openTelemetry;

    public ApacheHttpClientConfiguration(OpenTelemetry openTelemetry) {
        this.openTelemetry = openTelemetry;
    }

    // creates a new http client builder for constructing http clients with opentelemetry instrumentation
    public HttpClientBuilder createBuilder() {
        return ApacheHttpClientTelemetry.builder(openTelemetry).build().createHttpClientBuilder();
    }

    // creates a new http client with opentelemetry instrumentation
    public HttpClient newHttpClient() {
        return ApacheHttpClientTelemetry.builder(openTelemetry).build().createHttpClient();
    }
}