package com.hybridperf;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.Function;
import java.util.function.Supplier;

/** Ready-made HTTP GET scenario for {@link LoadTestRunner}. */
public final class HttpScenarios {

    private HttpScenarios() {
    }

    /** One shared HttpClient (thread-safe) reused by every virtual user - a real HTTP connection pool, not one-per-user. */
    public static Function<Integer, Supplier<Boolean>> get(String url) {
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().timeout(Duration.ofSeconds(10)).build();
        return virtualUserIndex -> () -> {
            try {
                HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
                return response.statusCode() >= 200 && response.statusCode() < 300;
            } catch (Exception e) {
                return false;
            }
        };
    }
}
