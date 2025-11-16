package com.otel.llm.controller;

import com.otel.llm.dto.StreamRequest;
import com.otel.llm.dto.StreamResponse;
import com.otel.llm.service.LlmService;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Scope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;

@RestController
@RequestMapping("/api/llm")
public class LlmStreamController {

    private static final Logger logger = LoggerFactory.getLogger(LlmStreamController.class);
    private final LlmService llmService;
    private final Tracer tracer;

    @Autowired
    public LlmStreamController(LlmService llmService, OpenTelemetry openTelemetry) {
        this.llmService = llmService;
        this.tracer = openTelemetry.getTracer(LlmStreamController.class.getName());
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<StreamResponse> streamCompletion(@RequestBody StreamRequest request) {
        Span span = tracer.spanBuilder("llm-stream-completion")
                .setAttribute("llm.model", request.getModel())
                .setAttribute("llm.prompt.length", request.getPrompt().length())
                .setAttribute("llm.max_tokens", request.getMaxTokens())
                .startSpan();

        try (Scope scope = span.makeCurrent()) {
            logger.info("Starting stream completion for model: {}", request.getModel());

            return llmService.streamCompletion(request)
                    .doOnNext(response -> {
                        span.addEvent("token-received");
                        logger.debug("Received token: {}", response.getContent());
                    })
                    .doOnComplete(() -> {
                        span.setAttribute("llm.tokens.generated", response -> response.getContent().length());
                        span.end();
                        logger.info("Stream completed successfully");
                    })
                    .doOnError(error -> {
                        span.recordException(error);
                        span.end();
                        logger.error("Stream failed", error);
                    })
                    .timeout(Duration.ofSeconds(30))
                    .onErrorResume(error -> {
                        logger.error("Stream timeout or error: {}", error.getMessage());
                        return Flux.empty();
                    });
        } catch (Exception e) {
            span.recordException(e);
            span.end();
            return Flux.error(e);
        }
    }

    @GetMapping("/health")
    public Mono<String> health() {
        return Mono.just("LLM Service is healthy");
    }
}