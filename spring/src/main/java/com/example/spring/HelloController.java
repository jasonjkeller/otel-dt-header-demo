package com.example.spring;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;

@RestController
public class HelloController {

    private final WebClient webClient = WebClient.create();

    @GetMapping("/hello")
    public String hello() {
        return webClient.get()
                .uri("http://localhost:8081")
                .headers(headers -> {
                    headers.put("nrns", Collections.singletonList(""));
                })
                .retrieve()
                .bodyToMono(String.class)
                .block();
    }
}