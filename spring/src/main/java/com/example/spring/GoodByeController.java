package com.example.spring;

import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@RestController
public class GoodByeController {

    @GetMapping("/goodbye")
    public String hello(@RequestHeader HttpHeaders headers) {
        headers.forEach((key, values) -> {
            System.out.println(String.format("Header: %s = %s", key, String.join(", ", values)));
        });

        return "Good Bye!";
    }
}