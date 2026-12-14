package com.edusmart.ai;

/** Any failure of the Python AI service or of the LLM behind it. Mapped to HTTP 502. */
public class AiServiceException extends RuntimeException {
    public AiServiceException(String message) { super(message); }

    public AiServiceException(String message, Throwable cause) { super(message, cause); }

    /** Translates the AI service's error contract into a message a teacher can understand. */
    public static AiServiceException fromStatus(int status, String body) {
        String b = body == null ? "" : body;
        if (status == 504 || b.contains("llm_timeout")) {
            return new AiServiceException("The AI provider did not answer in time, please retry");
        }
        if (b.contains("invalid_llm_output")) {
            return new AiServiceException("The AI produced an invalid quiz, please retry");
        }
        if (status == 502 || b.contains("llm_error")) {
            return new AiServiceException("The AI provider is unavailable, please retry later");
        }
        if (status == 401 || status == 403) {
            return new AiServiceException("The backend is not authorised to call the AI service (check AI_INTERNAL_TOKEN)");
        }
        return new AiServiceException("The AI service rejected the request (HTTP " + status + ")");
    }
}
