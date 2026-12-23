package com.kampusdolabi.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class ApiService {

    private static final String BASE_URL = "http://127.0.0.1:8080";

    private final HttpClient client = HttpClient.newHttpClient();

    public String testConnection() {

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BASE_URL + "/api/test"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                return response.body();
            }

            return "Sunucu hatasi: " + response.statusCode();

        } catch (Exception e) {
            return "Sunucuya baglanilamadi: " + e.getMessage();
        }
    }
}
