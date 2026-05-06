package com.campusiq.service;

import com.campusiq.dto.AiEventInsight;
import com.campusiq.entity.Event;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Service
public class OpenAiEventInsightService {

    private static final String DEFAULT_MODEL = "gpt-5.4-mini";
    private static final String TEMPORARY_UNAVAILABLE = "AI insights are temporarily unavailable.";
    private static final String FALLBACK_WHY_ATTEND =
        "This event is a strong chance to learn practical ideas, connect with peers, and gain exposure to campus opportunities.";

    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final String apiKey;
    private final String model;
    private final Map<Long, CacheEntry> cache = new ConcurrentHashMap<>();
    private final Map<Long, TextCacheEntry> whyAttendCache = new ConcurrentHashMap<>();

    public OpenAiEventInsightService(ObjectMapper objectMapper, Environment environment) {
        this.objectMapper = objectMapper;
        this.apiKey = normalize(environment.getProperty("OPENAI_API_KEY"));
        String configuredModel = normalize(environment.getProperty("OPENAI_MODEL"));
        this.model = configuredModel.isBlank() ? DEFAULT_MODEL : configuredModel;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(4000);
        requestFactory.setReadTimeout(8000);
        this.restClient = RestClient.builder()
            .baseUrl("https://api.openai.com")
            .requestFactory(requestFactory)
            .build();
    }

    public Optional<AiEventInsight> insightFor(Event event) {
        if (event == null || event.getId() == null || apiKey.isBlank()) {
            return Optional.empty();
        }

        String signature = signature(event);
        CacheEntry cacheEntry = cache.compute(event.getId(), (id, existingEntry) -> {
            if (existingEntry != null && existingEntry.signature().equals(signature)) {
                return existingEntry;
            }
            return new CacheEntry(signature, fetchInsight(event));
        });
        return Optional.of(cacheEntry.insight());
    }

    public String whyAttend(Event event) {
        if (event == null || event.getId() == null) {
            return FALLBACK_WHY_ATTEND;
        }
        if (apiKey.isBlank()) {
            return FALLBACK_WHY_ATTEND;
        }
        String signature = signature(event);
        TextCacheEntry cacheEntry = whyAttendCache.compute(event.getId(), (id, existingEntry) -> {
            if (existingEntry != null && existingEntry.signature().equals(signature)) {
                return existingEntry;
            }
            return new TextCacheEntry(signature, fetchWhyAttend(event));
        });
        return cacheEntry.value();
    }

    private AiEventInsight fetchInsight(Event event) {
        try {
            String responseBody = restClient.post()
                .uri("/v1/responses")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(buildRequest(event))
                .retrieve()
                .body(String.class);
            return parseInsight(responseBody);
        } catch (JsonProcessingException | RestClientException exception) {
            return AiEventInsight.unavailable(TEMPORARY_UNAVAILABLE);
        }
    }

    private String fetchWhyAttend(Event event) {
        try {
            String responseBody = restClient.post()
                .uri("/v1/responses")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(buildWhyAttendRequest(event))
                .retrieve()
                .body(String.class);
            String outputText = extractOutputText(objectMapper.readTree(responseBody)).trim();
            String cleaned = clean(outputText);
            return cleaned.isBlank() ? FALLBACK_WHY_ATTEND : cleaned;
        } catch (JsonProcessingException | RestClientException exception) {
            return FALLBACK_WHY_ATTEND;
        }
    }

    private Map<String, Object> buildWhyAttendRequest(Event event) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("model", model);
        request.put("input", """
            Write 2 to 3 short lines answering: "Why should I attend this event?"
            Keep it plain text, concise, and student-friendly.
            Event title: %s
            Event description: %s
            """.formatted(
                safe(event.getTitle()),
                safe(event.getDescription())
            ));
        return request;
    }

    private Map<String, Object> buildRequest(Event event) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("model", model);
        request.put("instructions", """
            You create concise, practical student-facing insights for a campus event.
            Return only the JSON object requested by the schema. Do not use markdown.
            Keep every field short enough for a dashboard panel.
            """);
        request.put("input", """
            Event title: %s
            Department: %s
            Category: %s
            Mode: %s
            Venue: %s
            Date: %s
            Time: %s
            Description: %s
            """.formatted(
                safe(event.getTitle()),
                safe(event.getDepartment()),
                safe(event.getCategory()),
                safe(event.getMode()),
                safe(event.getVenue()),
                event.getEventDate(),
                event.getEventTime(),
                safe(event.getDescription())
            ));
        request.put("text", Map.of("format", buildJsonSchema()));
        return request;
    }

    private Map<String, Object> buildJsonSchema() {
        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("summary", Map.of("type", "string"));
        properties.put("audience", Map.of("type", "string"));
        properties.put("skills", Map.of("type", "array", "items", Map.of("type", "string")));
        properties.put("careerValue", Map.of("type", "string"));
        properties.put("suggestedPrep", Map.of("type", "string"));

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("additionalProperties", false);
        schema.put("properties", properties);
        schema.put("required", List.of("summary", "audience", "skills", "careerValue", "suggestedPrep"));

        Map<String, Object> format = new LinkedHashMap<>();
        format.put("type", "json_schema");
        format.put("name", "campus_event_ai_insight");
        format.put("strict", true);
        format.put("schema", schema);
        return format;
    }

    private AiEventInsight parseInsight(String responseBody) throws JsonProcessingException {
        JsonNode response = objectMapper.readTree(responseBody);
        String outputText = extractOutputText(response).trim();
        if (outputText.isBlank()) {
            return AiEventInsight.unavailable(TEMPORARY_UNAVAILABLE);
        }

        JsonNode insight = objectMapper.readTree(extractJsonObject(outputText));
        List<String> skills = new ArrayList<>();
        for (JsonNode skill : insight.path("skills")) {
            String value = clean(skill.asText(""));
            if (!value.isBlank()) {
                skills.add(value);
            }
            if (skills.size() >= 5) {
                break;
            }
        }

        return AiEventInsight.available(
            clean(insight.path("summary").asText("")),
            clean(insight.path("audience").asText("")),
            skills,
            clean(insight.path("careerValue").asText("")),
            clean(insight.path("suggestedPrep").asText(""))
        );
    }

    private String extractOutputText(JsonNode response) {
        StringBuilder output = new StringBuilder();
        JsonNode directOutput = response.path("output_text");
        if (directOutput.isTextual()) {
            output.append(directOutput.asText());
        }
        for (JsonNode item : response.path("output")) {
            for (JsonNode content : item.path("content")) {
                if ("output_text".equals(content.path("type").asText()) && content.path("text").isTextual()) {
                    output.append(content.path("text").asText());
                }
            }
        }
        return output.toString();
    }

    private String extractJsonObject(String outputText) {
        int firstBrace = outputText.indexOf('{');
        int lastBrace = outputText.lastIndexOf('}');
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return outputText.substring(firstBrace, lastBrace + 1);
        }
        return outputText;
    }

    private String signature(Event event) {
        return String.join("|",
            String.valueOf(event.getId()),
            safe(event.getTitle()),
            safe(event.getDescription()),
            safe(event.getDepartment()),
            safe(event.getVenue()),
            safe(event.getCategory()),
            safe(event.getMode()),
            String.valueOf(event.getEventDate()),
            String.valueOf(event.getEventTime()),
            String.valueOf(event.getMaxParticipants())
        );
    }

    private String clean(String value) {
        return normalize(value).replaceAll("\\s+", " ");
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private record CacheEntry(String signature, AiEventInsight insight) {
    }

    private record TextCacheEntry(String signature, String value) {
    }
}
