package medfinder.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Flow;
import java.util.function.BiPredicate;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;

import medfinder.config.AppConfig;
import medfinder.exception.AiServiceException;
import org.junit.jupiter.api.Test;

/** Local transport tests; all provider responses are supplied by an HTTP stub. */
class HttpLlmClientTest {

    private static final String VALID_PROVIDER_RESPONSE =
            "{\"candidates\":[{\"content\":{\"parts\":["
                    + "{\"text\":\"{\\\"intent\\\":\\\"SEARCH\\\","
                    + "\\\"keywords\\\":[\\\"medicine\\\"]}\"}"
                    + "]}}]}";

    @Test
    void sendsRequestWithConfiguredTimeoutAndExtractsGeneratedText()
            throws IOException {
        HttpClientStub httpClient = new HttpClientStub(
                HttpClientStub.RETURN_RESPONSE, 200, VALID_PROVIDER_RESPONSE);
        HttpLlmClient client = new HttpLlmClient(
                config(true, "test key", 15), httpClient);

        String response = client.complete("fixed instructions", "medicine request");

        assertEquals("{\"intent\":\"SEARCH\",\"keywords\":[\"medicine\"]}",
                response);
        assertEquals("POST", httpClient.lastRequest().method());
        assertEquals(Duration.ofSeconds(15),
                httpClient.lastRequest().timeout().get());
        assertTrue(httpClient.lastRequest().uri().toString()
                .contains("models/gemini-flash-lite-latest:generateContent"));
        assertTrue(httpClient.lastRequest().uri().toString()
                .contains("key=test%20key"));
    }

    @Test
    void timeoutAndConnectionFailuresBecomeAiServiceException()
            throws IOException {
        HttpLlmClient timeoutClient = new HttpLlmClient(
                config(true, "test-key", 15),
                new HttpClientStub(HttpClientStub.TIMEOUT, 0, ""));
        expectAiFailure(timeoutClient);

        HttpLlmClient connectionClient = new HttpLlmClient(
                config(true, "test-key", 15),
                new HttpClientStub(HttpClientStub.CONNECTION_FAILURE, 0, ""));
        expectAiFailure(connectionClient);
    }

    @Test
    void restoresInterruptFlagWhenRequestIsInterrupted() throws IOException {
        HttpLlmClient client = new HttpLlmClient(
                config(true, "test-key", 15),
                new HttpClientStub(HttpClientStub.INTERRUPTED, 0, ""));

        expectAiFailure(client);

        assertTrue(Thread.currentThread().isInterrupted());
        Thread.interrupted();
    }

    @Test
    void rejectsMissingKeyAndNonSuccessfulProviderStatus() throws IOException {
        HttpClientStub noKeyTransport = new HttpClientStub(
                HttpClientStub.RETURN_RESPONSE, 200, VALID_PROVIDER_RESPONSE);
        HttpLlmClient noKeyClient = new HttpLlmClient(
                config(true, "", 15), noKeyTransport);
        expectAiFailure(noKeyClient);
        assertNull(noKeyTransport.lastRequest());

        HttpLlmClient errorStatusClient = new HttpLlmClient(
                config(true, "test-key", 15),
                new HttpClientStub(HttpClientStub.RETURN_RESPONSE, 503, ""));
        expectAiFailure(errorStatusClient);
    }

    private AppConfig config(boolean enabled, String apiKey, int timeoutSeconds)
            throws IOException {
        Path directory = Files.createTempDirectory("medfinder-http-client");
        Map<String, String> environment = new HashMap<>();
        environment.put("MEDFINDER_AI_ENABLED", String.valueOf(enabled));
        environment.put("MEDFINDER_AI_TIMEOUTSECONDS",
                String.valueOf(timeoutSeconds));
        environment.put("MEDFINDER_AI_KEY", apiKey);
        return new AppConfig(directory.resolve("missing.properties"), environment);
    }

    private void expectAiFailure(HttpLlmClient client) {
        try {
            client.complete("fixed instructions", "medicine request");
            fail("Expected the provider failure to become AiServiceException");
        } catch (AiServiceException expected) {
            assertTrue(expected.getMessage() != null);
        }
    }
}

/** Small synchronous HTTP client substitute that never opens a connection. */
final class HttpClientStub extends HttpClient {

    static final int RETURN_RESPONSE = 0;
    static final int TIMEOUT = 1;
    static final int CONNECTION_FAILURE = 2;
    static final int INTERRUPTED = 3;

    private final int behavior;
    private final int statusCode;
    private final String responseBody;
    private HttpRequest lastRequest;

    HttpClientStub(int behavior, int statusCode, String responseBody) {
        this.behavior = behavior;
        this.statusCode = statusCode;
        this.responseBody = responseBody;
    }

    HttpRequest lastRequest() {
        return lastRequest;
    }

    @Override
    public Optional<CookieHandler> cookieHandler() {
        return Optional.empty();
    }

    @Override
    public Optional<Duration> connectTimeout() {
        return Optional.empty();
    }

    @Override
    public Redirect followRedirects() {
        return Redirect.NEVER;
    }

    @Override
    public Optional<ProxySelector> proxy() {
        return Optional.empty();
    }

    @Override
    public SSLContext sslContext() {
        return null;
    }

    @Override
    public SSLParameters sslParameters() {
        return null;
    }

    @Override
    public Optional<Authenticator> authenticator() {
        return Optional.empty();
    }

    @Override
    public Version version() {
        return Version.HTTP_1_1;
    }

    @Override
    public Optional<Executor> executor() {
        return Optional.empty();
    }

    @Override
    public <T> HttpResponse<T> send(
            HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler)
            throws IOException, InterruptedException {
        this.lastRequest = request;
        if (behavior == TIMEOUT) {
            throw new HttpTimeoutException("simulated local timeout");
        }
        if (behavior == CONNECTION_FAILURE) {
            throw new IOException("simulated local connection failure");
        }
        if (behavior == INTERRUPTED) {
            throw new InterruptedException("simulated interruption");
        }
        HttpResponse.BodySubscriber<T> bodySubscriber = responseBodyHandler.apply(
                new HttpResponseInfoStub(statusCode));
        bodySubscriber.onSubscribe(new HttpSubscriptionStub());
        ByteBuffer responseBytes = ByteBuffer.wrap(
                responseBody.getBytes(StandardCharsets.UTF_8));
        bodySubscriber.onNext(Collections.singletonList(responseBytes));
        bodySubscriber.onComplete();
        T body = bodySubscriber.getBody().toCompletableFuture().join();
        return new HttpResponseStub<T>(request, statusCode, body);
    }

    @Override
    public <T> CompletableFuture<HttpResponse<T>> sendAsync(
            HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler) {
        return new CompletableFuture<>();
    }

    @Override
    public <T> CompletableFuture<HttpResponse<T>> sendAsync(
            HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler,
            HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
        return new CompletableFuture<>();
    }
}

/** HTTP response value used by the local transport test double. */
final class HttpResponseStub<T> implements HttpResponse<T> {

    private final HttpRequest request;
    private final int statusCode;
    private final T body;

    HttpResponseStub(HttpRequest request, int statusCode, T body) {
        this.request = request;
        this.statusCode = statusCode;
        this.body = body;
    }

    @Override
    public int statusCode() {
        return statusCode;
    }

    @Override
    public HttpRequest request() {
        return request;
    }

    @Override
    public Optional<HttpResponse<T>> previousResponse() {
        return Optional.empty();
    }

    @Override
    public HttpHeaders headers() {
        return HttpHeaders.of(Collections.<String, List<String>>emptyMap(),
                new HeaderFilter());
    }

    @Override
    public T body() {
        return body;
    }

    @Override
    public Optional<SSLSession> sslSession() {
        return Optional.empty();
    }

    @Override
    public URI uri() {
        return request.uri();
    }

    @Override
    public HttpClient.Version version() {
        return HttpClient.Version.HTTP_1_1;
    }
}

/** Response metadata supplied to the fake client's body handler. */
final class HttpResponseInfoStub implements HttpResponse.ResponseInfo {

    private final int statusCode;

    HttpResponseInfoStub(int statusCode) {
        this.statusCode = statusCode;
    }

    @Override
    public int statusCode() {
        return statusCode;
    }

    @Override
    public HttpHeaders headers() {
        return HttpHeaders.of(Collections.<String, List<String>>emptyMap(),
                new HeaderFilter());
    }

    @Override
    public HttpClient.Version version() {
        return HttpClient.Version.HTTP_1_1;
    }
}

/** No-op subscription used to deliver a canned body synchronously. */
final class HttpSubscriptionStub implements Flow.Subscription {

    @Override
    public void request(long count) {
    }

    @Override
    public void cancel() {
    }
}

/** Accepts every header while the fake response exposes no header values. */
final class HeaderFilter implements BiPredicate<String, String> {

    @Override
    public boolean test(String name, String value) {
        return true;
    }
}
