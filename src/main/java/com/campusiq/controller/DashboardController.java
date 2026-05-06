package com.campusiq.controller;

import com.campusiq.dto.EventRecommendation;
import com.campusiq.dto.EventInsight;
import com.campusiq.entity.Event;
import com.campusiq.entity.Role;
import com.campusiq.entity.User;
import com.campusiq.service.CampusIqScoreService;
import com.campusiq.service.EventService;
import com.campusiq.service.EventIntelligenceService;
import com.campusiq.service.RecommendationService;
import com.campusiq.service.RegistrationService;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class DashboardController {

    private final EventService eventService;
    private final RegistrationService registrationService;
    private final RecommendationService recommendationService;
    private final EventIntelligenceService eventIntelligenceService;
    private final CampusIqScoreService campusIqScoreService;

    public DashboardController(
        EventService eventService,
        RegistrationService registrationService,
        RecommendationService recommendationService,
        EventIntelligenceService eventIntelligenceService,
        CampusIqScoreService campusIqScoreService
    ) {
        this.eventService = eventService;
        this.registrationService = registrationService;
        this.recommendationService = recommendationService;
        this.eventIntelligenceService = eventIntelligenceService;
        this.campusIqScoreService = campusIqScoreService;
    }

    @GetMapping("/")
    public String home(@ModelAttribute("currentUser") User currentUser) {
        if (currentUser == null) {
            return "landing";
        }
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(@ModelAttribute("currentUser") User currentUser, Model model) {
        if (currentUser == null) {
            return "redirect:/auth/login";
        }
        if (currentUser != null && currentUser.getRole() == Role.ADMIN) {
            return "redirect:/admin/dashboard";
        }

        List<Event> events = eventService.findAllEvents();
        List<EventRecommendation> recommendations = recommendationService.recommendFor(currentUser, 10);
        List<EventInsight> eventInsights = eventIntelligenceService.enrich(events, currentUser, recommendations);
        model.addAttribute("events", events);
        model.addAttribute("eventInsights", eventInsights);
        model.addAttribute("trendingEventInsights", eventIntelligenceService.topTrending(eventInsights, 4));
        model.addAttribute("myRegistrationCount", registrationService.countForUser(currentUser));
        model.addAttribute("recommendations", recommendations.stream().limit(6).toList());
        model.addAttribute("campusIqScore", campusIqScoreService.calculateFor(currentUser));
        return "dashboard";
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "access-denied";
    }
}
