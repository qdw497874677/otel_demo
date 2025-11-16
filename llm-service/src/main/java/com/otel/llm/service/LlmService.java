package com.otel.llm.service;

import com.otel.llm.dto.StreamRequest;
import com.otel.llm.dto.StreamResponse;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.UUID;

@Service
public class LlmService {

    private static final Logger logger = LoggerFactory.getLogger(LlmService.class);
    private final WebClient webClient;
    private final Tracer tracer;

    @Autowired
    public LlmService(WebClient.Builder webClientBuilder, OpenTelemetry openTelemetry) {
        this.tracer = openTelemetry.getTracer(LlmService.class.getName());
        this.webClient = webClientBuilder
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                .build();
    }

    public Flux<StreamResponse> streamCompletion(StreamRequest request) {
        Span span = tracer.spanBuilder("llm-external-call")
                .setAttribute("llm.external.service", "mock-llm")
                .setAttribute("llm.request.tokens", estimateTokens(request.getPrompt()))
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            logger.info("Calling external LLM service for model: {}", request.getModel());

            return mockExternalLlmCall(request)
                    .doOnNext(response -> {
                        span.addEvent("external-token-received");
                        logger.debug("Received token from external service");
                    })
                    .doOnComplete(() -> {
                        span.setAttribute("llm.external.tokens.generated", response -> response.getContent().length());
                        span.end();
                    })
                    .doOnError(error -> {
                        span.recordException(error);
                        span.end();
                        logger.error("External LLM call failed", error);
                    })
                    .onErrorResume(error -> {
                        logger.error("Fallback to mock response due to error: {}", error.getMessage());
                        return mockFallbackResponse(request);
                    });
        } catch (Exception e) {
            span.recordException(e);
            span.end();
            return Flux.error(e);
        }
    }

    private Flux<StreamResponse> mockExternalLlmCall(StreamRequest request) {
        return Flux.interval(Duration.ofMillis(100))
                .take(request.getMaxTokens())
                .map(i -> {
                    String content = generateToken(request.getPrompt(), (int) (long) i);
                    return new StreamResponse(UUID.randomUUID().toString(), request.getModel(), content);
                })
                .concatWithValues(new StreamResponse(UUID.randomUUID().toString(), request.getModel(), "[DONE]"));
    }

    private Flux<StreamResponse> mockFallbackResponse(StreamRequest request) {
        String fallbackContent = "This is a fallback response due to service unavailability.";
        return Flux.just(new StreamResponse(UUID.randomUUID().toString(), request.getModel(), fallbackContent));
    }

    private String generateToken(String prompt, int tokenIndex) {
        String[] words = prompt.split("\\s+");
        if (tokenIndex < words.length) {
            return words[tokenIndex] + " ";
        } else {
            return "generated-" + tokenIndex + " ";
        }
    }

    private int estimateTokens(String text) {
        return text.split("\\s+").length;
    }
}