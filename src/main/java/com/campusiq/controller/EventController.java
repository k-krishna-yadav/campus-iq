package com.campusiq.controller;

import com.campusiq.dto.EventInsight;
import com.campusiq.dto.EventRecommendation;
import com.campusiq.entity.Event;
import com.campusiq.entity.InteractionType;
import com.campusiq.entity.Registration;
import com.campusiq.entity.User;
import com.campusiq.service.EventService;
import com.campusiq.service.EventIntelligenceService;
import com.campusiq.service.InteractionService;
import com.campusiq.service.OpenAiEventInsightService;
import com.campusiq.service.RecommendationService;
import com.campusiq.service.RegistrationService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class EventController {

    private final EventService eventService;
    private final RegistrationService registrationService;
    private final RecommendationService recommendationService;
    private final EventIntelligenceService eventIntelligenceService;
    private final InteractionService interactionService;
    private final OpenAiEventInsightService openAiEventInsightService;

    public EventController(
        EventService eventService,
        RegistrationService registrationService,
        RecommendationService recommendationService,
        EventIntelligenceService eventIntelligenceService,
        InteractionService interactionService,
        OpenAiEventInsightService openAiEventInsightService
    ) {
        this.eventService = eventService;
        this.registrationService = registrationService;
        this.recommendationService = recommendationService;
        this.eventIntelligenceService = eventIntelligenceService;
        this.interactionService = interactionService;
        this.openAiEventInsightService = openAiEventInsightService;
    }

    @GetMapping("/events")
    public String events(
        @RequestParam(name = "q", required = false) String query,
        @ModelAttribute("currentUser") User currentUser,
        Model model
    ) {
        if (currentUser == null) {
            return "redirect:/auth/login";
        }
        List<Event> events = eventService.searchEvents(query);
        List<EventRecommendation> recommendations = recommendationService.recommendFor(currentUser, 50);
        model.addAttribute("events", events);
        model.addAttribute("eventInsights", eventIntelligenceService.enrich(events, currentUser, recommendations));
        model.addAttribute("query", query == null ? "" : query);
        model.addAttribute("recommendations", recommendations.stream().limit(4).toList());
        return "events/list";
    }

    @GetMapping("/events/{id}/open")
    public String openEvent(@PathVariable Long id, @ModelAttribute("currentUser") User currentUser) {
        if (currentUser == null) {
            return "redirect:/auth/login";
        }
        eventService.getEvent(id);
        interactionService.recordCurrentUser(id, InteractionType.CLICK);
        return "redirect:/events/" + id;
    }

    @GetMapping("/events/{id}")
    public String eventDetails(@PathVariable Long id, @ModelAttribute("currentUser") User currentUser, Model model) {
        if (currentUser == null) {
            return "redirect:/auth/login";
        }
        Event event = eventService.getEvent(id);
        interactionService.recordCurrentUser(id, InteractionType.VIEW);
        List<EventRecommendation> recommendations = recommendationService.recommendFor(currentUser, 50);
        Optional<EventRecommendation> recommendation = recommendations.stream()
            .filter(candidate -> candidate.getEvent().getId().equals(event.getId()))
            .findFirst();
        EventInsight insight = eventIntelligenceService.enrich(event, currentUser, recommendation.orElse(null));
        long registeredCount = insight.getRegisteredCount();
        model.addAttribute("event", event);
        model.addAttribute("insight", insight);
        model.addAttribute("registeredCount", registeredCount);
        model.addAttribute("remainingSeats", insight.getRemainingSeats());
        model.addAttribute("alreadyRegistered", insight.isRegistered());
        model.addAttribute("isFull", insight.isFull());
        String shareUrl = ServletUriComponentsBuilder.fromCurrentRequestUri().toUriString();
        model.addAttribute("shareUrl", shareUrl);
        model.addAttribute("shareText", "Check out this CampusIQ event: " + event.getTitle());
        model.addAttribute("mapEmbedUrl", buildMapEmbedUrl(event.getVenue()));
        model.addAttribute("whyAttend", openAiEventInsightService.whyAttend(event));
        openAiEventInsightService.insightFor(event)
            .ifPresent(aiInsight -> model.addAttribute("aiInsight", aiInsight));
        return "events/detail";
    }

    @PostMapping("/events/{id}/register")
    public String registerForEvent(
        @PathVariable Long id,
        @RequestParam(name = "next", required = false) String next,
        @RequestParam(name = "q", required = false) String query,
        @ModelAttribute("currentUser") User currentUser,
        RedirectAttributes redirectAttributes
    ) {
        if (currentUser == null) {
            return "redirect:/auth/login";
        }
        try {
            registrationService.registerCurrentUser(id);
            redirectAttributes.addFlashAttribute("success", "Registration confirmed.");
        } catch (IllegalStateException | IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return redirectAfterEventAction(id, next, query);
    }

    @PostMapping("/events/{id}/unregister")
    public String unregisterFromEvent(
        @PathVariable Long id,
        @RequestParam(name = "next", required = false) String next,
        @RequestParam(name = "q", required = false) String query,
        @ModelAttribute("currentUser") User currentUser,
        RedirectAttributes redirectAttributes
    ) {
        if (currentUser == null) {
            return "redirect:/auth/login";
        }
        try {
            registrationService.unregisterCurrentUser(id);
            redirectAttributes.addFlashAttribute("success", "Registration cancelled.");
        } catch (IllegalStateException | IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("error", exception.getMessage());
        }
        return redirectAfterEventAction(id, next, query);
    }

    @GetMapping("/my-registrations")
    public String myRegistrations(@ModelAttribute("currentUser") User currentUser, Model model) {
        if (currentUser == null) {
            return "redirect:/auth/login";
        }
        List<Registration> registrations = registrationService.findForUser(currentUser);
        List<EventInsight> registrationInsights = eventIntelligenceService.enrich(
            registrations.stream().map(Registration::getEvent).toList(),
            currentUser,
            List.of()
        );
        Map<Long, EventInsight> registrationInsightsByEvent = registrationInsights.stream()
            .collect(Collectors.toMap(insight -> insight.getEvent().getId(), Function.identity()));
        model.addAttribute("registrations", registrations);
        model.addAttribute("registrationInsights", registrationInsightsByEvent);
        model.addAttribute("myRegistrationCount", registrations.size());
        model.addAttribute("recommendations", recommendationService.recommendFor(currentUser, 3));
        return "registrations/my";
    }

    private String redirectAfterEventAction(Long eventId, String next, String query) {
        if ("dashboard".equals(next)) {
            return "redirect:/dashboard";
        }
        if ("events".equals(next)) {
            if (query != null && !query.isBlank()) {
                return "redirect:/events?q=" + UriUtils.encodeQueryParam(query, StandardCharsets.UTF_8);
            }
            return "redirect:/events";
        }
        if ("my-registrations".equals(next)) {
            return "redirect:/my-registrations";
        }
        return "redirect:/events/" + eventId;
    }

    private String buildMapEmbedUrl(String location) {
        if (location == null || location.isBlank()) {
            return "";
        }
        return "https://www.google.com/maps?q="
            + UriUtils.encodeQueryParam(location.trim(), StandardCharsets.UTF_8)
            + "&output=embed";
    }
}
