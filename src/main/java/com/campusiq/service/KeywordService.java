package com.campusiq.service;

import com.campusiq.entity.Event;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;

@Service
public class KeywordService {

    private static final Pattern SPLIT_PATTERN = Pattern.compile("[^a-zA-Z0-9]+");
    private static final Set<String> STOP_WORDS = Set.of(
        "with", "from", "your", "campus", "event", "session", "workshop", "meet", "this", "that",
        "into", "and", "the", "for", "students", "student", "smart", "live", "level", "next"
    );
    private static final Map<String, String> DISPLAY_TAGS = Map.ofEntries(
        Map.entry("ai", "AI"),
        Map.entry("artificial", "AI"),
        Map.entry("intelligence", "AI"),
        Map.entry("machine", "ML"),
        Map.entry("learning", "ML"),
        Map.entry("hackathon", "Hackathon"),
        Map.entry("coding", "Coding"),
        Map.entry("code", "Coding"),
        Map.entry("developer", "Coding"),
        Map.entry("web", "Web"),
        Map.entry("robotics", "Robotics"),
        Map.entry("startup", "Startup"),
        Map.entry("entrepreneurship", "Startup"),
        Map.entry("design", "Design"),
        Map.entry("product", "Product"),
        Map.entry("data", "Data"),
        Map.entry("cyber", "Cybersecurity"),
        Map.entry("security", "Cybersecurity"),
        Map.entry("cloud", "Cloud"),
        Map.entry("finance", "Finance"),
        Map.entry("marketing", "Marketing"),
        Map.entry("leadership", "Leadership"),
        Map.entry("music", "Music"),
        Map.entry("sports", "Sports")
    );

    public Set<String> keywords(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        String[] parts = SPLIT_PATTERN.split(text.toLowerCase(Locale.ROOT));
        Set<String> words = new LinkedHashSet<>();
        for (String part : parts) {
            if (part.length() >= 3 && !STOP_WORDS.contains(part)) {
                words.add(part);
            }
        }
        return words;
    }

    public Set<String> keywords(Event event) {
        if (event == null) {
            return Set.of();
        }
        Set<String> words = new LinkedHashSet<>(keywords(event.getTitle()));
        words.addAll(keywords(event.getDescription()));
        words.addAll(keywords(event.getDepartment()));
        return words;
    }

    public Set<String> displayTags(Event event) {
        Set<String> tags = new LinkedHashSet<>();
        if (event != null) {
            addDisplayTags(tags, keywords(event.getTitle()));
            addDisplayTags(tags, keywords(event.getDescription()));
            addDisplayTags(tags, keywords(event.getDepartment()));
        }
        if (tags.isEmpty() && event != null && event.getDepartment() != null && !event.getDepartment().isBlank()) {
            tags.add(event.getDepartment());
        }
        return tags;
    }

    private void addDisplayTags(Set<String> tags, Set<String> keywords) {
        for (String keyword : keywords) {
            String tag = DISPLAY_TAGS.get(keyword);
            if (tag != null) {
                tags.add(tag);
            }
            if (tags.size() >= 4) {
                break;
            }
        }
    }

    public String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
