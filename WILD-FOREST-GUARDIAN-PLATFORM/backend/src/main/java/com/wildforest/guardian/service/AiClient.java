package com.wildforest.guardian.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.wildforest.guardian.config.AppProperties;
import com.wildforest.guardian.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class AiClient {
    private static final Logger log = LoggerFactory.getLogger(AiClient.class);

    private final RestClient client;
    private final ObjectMapper objectMapper;
    private final String baseUrl;

    public AiClient(AppProperties properties, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.baseUrl = properties.getAi().getBaseUrl();
        Duration timeout = Duration.ofSeconds(Math.max(5, properties.getAi().getTimeoutSeconds()));
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(timeout);
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public boolean isUp() {
        try {
            JsonNode response = client.get().uri("/health").retrieve().body(JsonNode.class);
            return response != null && "ok".equalsIgnoreCase(response.path("status").asText());
        } catch (Exception ex) {
            return false;
        }
    }

    public JsonNode classifyLandcover(byte[] image, String filename) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("image_base64", Base64.getEncoder().encodeToString(image));
        body.put("filename", filename);
        return post("/v1/landcover/classify", body, "land-cover classification");
    }

    public JsonNode detectChange(byte[] before, byte[] after, double[] bbox) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("before_image_base64", Base64.getEncoder().encodeToString(before));
        body.put("after_image_base64", Base64.getEncoder().encodeToString(after));
        ArrayNode bounds = body.putArray("bbox");
        if (bbox != null && bbox.length == 4) {
            for (double v : bbox) bounds.add(v);
        }
        return post("/v1/change-detection/analyze", body, "change detection");
    }

    public JsonNode classifyWildlife(byte[] image, String filename) {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("image_base64", Base64.getEncoder().encodeToString(image));
        body.put("filename", filename);
        return post("/v1/wildlife/classify", body, "wildlife classification");
    }

    public JsonNode vegetationAnomaly(List<Double> values, Double baselineMean, Double baselineStd) {
        ObjectNode body = objectMapper.createObjectNode();
        ArrayNode arr = body.putArray("values");
        values.forEach(arr::add);
        if (baselineMean != null) body.put("baseline_mean", baselineMean);
        if (baselineStd != null) body.put("baseline_std", baselineStd);
        return post("/v1/vegetation/anomaly", body, "vegetation anomaly detection");
    }

    public JsonNode fireRisk(Map<String, Object> inputs) {
        return post("/v1/fire-risk/estimate", objectMapper.valueToTree(inputs), "fire-risk estimation");
    }

    public JsonNode biodiversityTrend(List<Map<String, Object>> series) {
        ObjectNode body = objectMapper.createObjectNode();
        ArrayNode arr = body.putArray("series");
        series.forEach(item -> arr.add(objectMapper.valueToTree(item)));
        return post("/v1/biodiversity/trend", body, "biodiversity trend analysis");
    }

    private JsonNode post(String path, JsonNode body, String operation) {
        try {
            return client.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(body)
                    .retrieve().body(JsonNode.class);
        } catch (RestClientResponseException ex) {
            String detail = ex.getResponseBodyAsString();
            log.warn("AI {} failed with status {}: {}", operation, ex.getStatusCode().value(), detail);
            if (ex.getStatusCode().value() == 422) {
                throw ApiException.badRequest("AI service rejected the input: " + truncate(detail));
            }
            throw ApiException.serviceUnavailable("AI service error during " + operation + ": " + truncate(detail));
        } catch (ResourceAccessException ex) {
            log.warn("AI service unreachable at {}: {}", baseUrl, ex.getMessage());
            throw ApiException.serviceUnavailable("AI service is unavailable at " + baseUrl
                    + ". Start the FastAPI service (ai-service) and retry.");
        } catch (Exception ex) {
            log.error("Unexpected AI client failure", ex);
            throw ApiException.serviceUnavailable("AI service is unavailable at " + baseUrl);
        }
    }

    private String truncate(String s) {
        if (s == null) return "";
        return s.length() > 300 ? s.substring(0, 300) + "..." : s;
    }
}
