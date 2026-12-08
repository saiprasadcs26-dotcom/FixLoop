package com.fixloop.service;

import com.google.genai.Client;
import com.google.genai.errors.ApiException;
import com.google.genai.gaos.models.interactions.Content;
import com.google.genai.gaos.models.interactions.CreateModelInteraction;
import com.google.genai.gaos.models.interactions.CreateModelInteractionResponseFormat;
import com.google.genai.gaos.models.interactions.DocumentContent;
import com.google.genai.gaos.models.interactions.DocumentContentMimeType;
import com.google.genai.gaos.models.interactions.GenerationConfig;
import com.google.genai.gaos.models.interactions.ImageContent;
import com.google.genai.gaos.models.interactions.ImageContentMimeType;
import com.google.genai.gaos.models.interactions.Interaction;
import com.google.genai.gaos.models.interactions.InteractionsInput;
import com.google.genai.gaos.models.interactions.Model;
import com.google.genai.gaos.models.interactions.ResponseFormat;
import com.google.genai.gaos.models.interactions.TextContent;
import com.google.genai.gaos.models.interactions.TextResponseFormat;
import com.google.genai.gaos.models.interactions.TextResponseFormatMimeType;
import com.google.genai.gaos.models.interactions.ThinkingLevel;
import com.google.genai.gaos.models.operations.CreateInteractionRequestBody;
import com.google.genai.gaos.models.operations.CreateInteractionResponse;
import com.google.genai.types.HttpOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Calls the Gemini Interactions API using the official Google Gen AI Java SDK. */
@Component
public class GoogleGenAiGateway implements GeminiGateway {

    private static final Logger log = LoggerFactory.getLogger(GoogleGenAiGateway.class);
    private static final List<String> FALLBACK_MODELS =
            List.of("gemini-4-argon", "gemini-3.5-flash-lite", "gemini-3.1-flash-lite");

    private final List<String> candidateModels;
    private final Client client;

    public GoogleGenAiGateway(
            @Value("${app.gemini.api-key:}") String apiKey,
            @Value("${app.gemini.model:gemini-4-hydrogen}") String model) {
        Set<String> models = new LinkedHashSet<>();
        if (model != null && !model.isBlank()) {
            models.add(model.trim());
        }
        models.addAll(FALLBACK_MODELS);
        this.candidateModels = List.copyOf(models);
        // Interactions multimodal content arrays require v1beta on the Developer API (java-genai 2.x defaults to v1).
        // Set an explicit 35s request timeout so stalled upstream calls fail over cleanly instead of hanging indefinitely.
        this.client = (apiKey == null || apiKey.isBlank())
                ? null
                : Client.builder()
                        .apiKey(apiKey.trim())
                        .httpOptions(HttpOptions.builder().apiVersion("v1beta").timeout(35_000).build())
                        .build();
    }

    @Override
    public String generateStructuredJson(String systemInstruction, String prompt, Map<String, Object> jsonSchema) {
        return runStructuredInteraction(systemInstruction, InteractionsInput.of(prompt), jsonSchema);
    }

    @Override
    public String generateStructuredJsonWithMedia(String systemInstruction, String prompt, byte[] mediaBytes,
                                                  String mimeType, Map<String, Object> jsonSchema) {
        String base64 = Base64.getEncoder().encodeToString(mediaBytes);
        Content mediaContent = switch (mimeType) {
            case "application/pdf" -> DocumentContent.builder()
                    .data(base64)
                    .mimeType(DocumentContentMimeType.APPLICATION_PDF)
                    .build();
            case "image/png" -> ImageContent.builder()
                    .data(base64)
                    .mimeType(ImageContentMimeType.IMAGE_PNG)
                    .build();
            default -> ImageContent.builder()
                    .data(base64)
                    .mimeType(ImageContentMimeType.IMAGE_JPEG)
                    .build();
        };
        Content textContent = TextContent.builder().text(prompt).build();
        return runStructuredInteraction(systemInstruction,
                InteractionsInput.ofContent(List.of(mediaContent, textContent)), jsonSchema);
    }

    private String runStructuredInteraction(String systemInstruction, InteractionsInput input,
                                            Map<String, Object> jsonSchema) {
        if (client == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "AI service is not configured. Set GEMINI_API_KEY in your environment.");
        }
        CreateModelInteractionResponseFormat format = CreateModelInteractionResponseFormat.of(
                ResponseFormat.of(
                        TextResponseFormat.builder()
                                .mimeType(TextResponseFormatMimeType.APPLICATION_JSON)
                                .schema(jsonSchema)
                                .build()));

        RuntimeException lastError = null;
        for (int i = 0; i < candidateModels.size(); i++) {
            String candidateModel = candidateModels.get(i);
            boolean hasNext = i + 1 < candidateModels.size();
            try {
                return invokeInteraction(candidateModel, systemInstruction, input, format);
            } catch (ApiException e) {
                lastError = e;
                int code = e.code();
                if (hasNext && (code == 429 || code >= 500 || code == 404)) {
                    log.warn("Model {} returned HTTP {}, falling back to next candidate model", candidateModel, code);
                    continue;
                }
                log.warn("AI interaction failed on model {} (HTTP {}): {}", candidateModel, code, e.getMessage(), e);
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "AI request failed. Please try again.");
            } catch (ResponseStatusException e) {
                throw e;
            } catch (RuntimeException e) {
                lastError = e;
                if (hasNext) {
                    log.warn("AI interaction failed on model {}: {}, falling back to next candidate model",
                            candidateModel, e.getMessage());
                    continue;
                }
                log.warn("AI interaction failed on model {}: {}", candidateModel, e.getMessage(), e);
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "AI request failed. Please try again.");
            }
        }
        log.warn("All AI candidate models failed: {}", lastError != null ? lastError.getMessage() : "unknown", lastError);
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "AI service is temporarily unavailable. Please try again.");
    }

    private String invokeInteraction(String targetModel, String systemInstruction, InteractionsInput input,
                                     CreateModelInteractionResponseFormat format) {
        CreateModelInteraction params = CreateModelInteraction.builder()
                .model(Model.of(targetModel))
                .systemInstruction(systemInstruction)
                .input(input)
                .generationConfig(GenerationConfig.builder().thinkingLevel(ThinkingLevel.LOW).build())
                .responseFormat(format)
                .store(false)
                .build();
        CreateInteractionResponse response = client.interactions.create(CreateInteractionRequestBody.of(params));
        Interaction interaction = response.interaction()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "No response returned from AI service."));
        return interaction.outputText()
                .filter(text -> !text.isBlank())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "AI service returned an empty response."));
    }
}
