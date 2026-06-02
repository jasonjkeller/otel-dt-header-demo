# OTel DT Header Demo

This project contains two applications, `spring` and `otel-server`, used to test sending distributed tracing headers from `spring` to `otel-server`.

## Requirements
* Java 21+
* Java agent 9.2.0+

## spring app

A simple SpringBoot app with a controller accessible at: http://localhost:8080

The `HelloController` (http://localhost:8080/hello) makes an external call (using Spring `WebClient`) to the `otel-server` (at http://localhost:8081).

The `GoodByeController` (http://localhost:8080/goodbye) simply prints out the request headers it received when called.

### VM options

Run with the following VM options:

```
-javaagent:/path/to/newrelic/newrelic-agent-9.2.0.jar
-Dnewrelic.config.log_level=info
-Dnewrelic.config.audit_mode=false
-Dnewrelic.config.log_file_name=spring.log
-Dnewrelic.config.app_name=spring
-Dnewrelic.config.lite_mode=false
-Dnewrelic.config.class_transformer.com.newrelic.instrumentation.opentelemetry-sdk-extension-autoconfigure-1.28.0.enabled=true
-Dnewrelic.config.class_transformer.com.newrelic.instrumentation.opentelemetry-sdk-extension-autoconfigure-1.59.0.enabled=true
```

## otel-server app

A simple `HttpServer` that logs the distributed tracing headers that it receives from inbound requests and optionally starts an OTel span. The main logic occurs in `TraceHeaderHandler.handle`.

This app is accessible at: http://localhost:8081

### VM options

Run with the following VM options:

```
-agentlib:jdwp=transport=dt_socket,server=y,suspend=n,address=*:5005
-javaagent:/path/to/newrelic/newrelic-agent-9.2.0.jar
-Dnewrelic.config.log_level=info
-Dnewrelic.config.audit_mode=false
-Dnewrelic.config.log_file_name=otel-server.log
-Dnewrelic.config.app_name=otel-server
-Dnewrelic.config.lite_mode=true
-Dnewrelic.config.class_transformer.com.newrelic.instrumentation.opentelemetry-sdk-extension-autoconfigure-1.28.0.enabled=true
-Dnewrelic.config.class_transformer.com.newrelic.instrumentation.opentelemetry-sdk-extension-autoconfigure-1.59.0.enabled=true
```

This app runs with `lite_mode: true` so that all Java agent instrumentation is disabled except for the `opentelemetry-sdk-extension-autoconfigure` modules, which are explicitly enabled. Otherwise, the `com.newrelic.instrumentation.sun-net-httpserver` instrumentation would apply and start a transaction. Lite mode allows for the hybrid agent instrumentation to be responsible for starting transactions.

## General Flow

* `spring`
  * Hit http://localhost:8080/hello
    * this adds a `nrns` header to the request (to mimic the header being set by the agent)
    * makes an external call to `otel-server` at http://localhost:8081
      * `otel-server`
        * handles request and passes it to `TraceHeaderHandler` to create an `HttpContext`
          * `TraceHeaderHandler.handle` creates a `SpanContext` using the inbound headers and then starts a `SpanKind.SERVER` `Span`, which starts a NR transaction. The `nrns` header is parsed and added to the Span as the `new_relic_not_sampled` attribute.
          * header values are logged out
          * an external call is made back to http://localhost:8080/goodbye using the Apache HttpClient 5, which is instrumented by OpenTelemetry standalone instrumentation
            * `spring`
              *  `GoodByeController` handles the request and prints out headers it received

