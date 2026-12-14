package com.edusmart.ai;

import com.edusmart.ai.AiPayloads.*;
import com.edusmart.config.AppProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;

/** REST client of the Python FastAPI service. Authentication: shared secret header X-Internal-Token. */
@Component
public class AiServiceClient {
    private final RestClient client;

    public AiServiceClient(AppProperties props, RestClient.Builder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(props.ai().timeoutSeconds()));
        this.client = builder.baseUrl(props.ai().baseUrl())
                .defaultHeader("X-Internal-Token", props.ai().internalToken())
                .requestFactory(factory)
                .build();
    }

    public GeneratedQuizPayload generateQuiz(GenerateQuizPayload request) {
        return post("/api/ai/generate-quiz", request, GeneratedQuizPayload.class);
    }

    public PerformanceExplanation explainPerformance(ExplainPerformancePayload request) {
        return post("/api/ai/explain-performance", request, PerformanceExplanation.class);
    }

    private <T> T post(String uri, Object body, Class<T> type) {
        try {
            T result = client.post().uri(uri).body(body).retrieve().body(type);
            if (result == null) {
                throw new AiServiceException("The AI service returned an empty response");
            }
            return result;
        } catch (RestClientResponseException e) {
            throw AiServiceException.fromStatus(e.getStatusCode().value(), e.getResponseBodyAsString());
        } catch (ResourceAccessException e) {
            throw new AiServiceException("The AI service is unreachable", e);
        } catch (RestClientException e) {
            throw new AiServiceException("Unexpected response from the AI service", e);
        }
    }
}
