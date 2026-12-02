package com.fixloop.service;

import java.util.Map;

/** Abstraction over the Gemini Interactions API for testability and clean separation of concerns. */
public interface GeminiGateway {

    String generateStructuredJson(String systemInstruction, String prompt, Map<String, Object> jsonSchema);

    String generateStructuredJsonWithMedia(String systemInstruction, String prompt, byte[] mediaBytes,
                                           String mimeType, Map<String, Object> jsonSchema);
}
