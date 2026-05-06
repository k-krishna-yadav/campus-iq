package com.campusiq.controller;

import com.campusiq.dto.EventRequest;
import com.campusiq.dto.EventInsight;
import com.campusiq.entity.Event;
import com.campusiq.entity.User;
import com.campusiq.service.EventService;
import com.campusiq.service.EventIntelligenceService;
import com.campusiq.service.RegistrationService;
import com.campusiq.service.UserService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;
    private final EventService eventService;
    private final RegistrationService registrationService;
    private final EventIntelligenceService eventIntelligenceService;

    public AdminController(
        UserService userService,
        EventService eventService,
        RegistrationService registrationService,
        EventIntelligenceService eventIntelligenceService
    ) {
        this.userService = userService;
        this.eventService = eventService;
        this.registrationService = registrationService;
        this.eventIntelligenceService = eventIntelligenceService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<Event> events = eventService.findAllEvents();
        List<EventInsight> eventInsights = eventIntelligenceService.enrich(events, null, List.of());
        model.addAttribute("totalUsers", userService.countUsers());
        model.addAttribute("totalEvents", eventService.countEvents());
        model.addAttribute("totalRegistrations", registrationService.countRegistrations());
        model.addAttribute("upcomingEvents", eventService.countUpcomingEvents());
        model.addAttribute("pastEvents", eventService.countPastEvents());
        model.addAttribute("events", events);
        model.addAttribute("eventInsights", eventInsights);
        model.addAttribute("popularEventInsights", eventIntelligenceService.topPopular(eventInsights, 5));
        model.addAttribute("registrations", registrationService.findAllRegistrations());
        return "admin/dashboard";
    }

    @GetMapping("/events/new")
    public String newEvent(Model model) {
        if (!model.containsAttribute("eventRequest")) {
            model.addAttribute("eventRequest", new EventRequest());
        }
        model.addAttribute("pageTitle", "Create Event");
        model.addAttribute("formAction", "/admin/events");
        return "admin/event-form";
    }

    @PostMapping("/events")
    public String createEvent(
        @Valid @ModelAttribute EventRequest eventRequest,
        BindingResult bindingResult,
        @ModelAttribute("currentUser") User currentUser,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Create Event");
            model.addAttribute("formAction", "/admin/events");
            return "admin/event-form";
        }
        eventService.createEvent(eventRequest, currentUser);
        redirectAttributes.addFlashAttribute("success", "Event created successfully.");
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/events/{id}/edit")
    public String editEvent(@PathVariable Long id, @ModelAttribute("currentUser") User currentUser, Model model) {
        Event event = eventService.getEvent(id);
        if (!eventService.canManageEvent(event, currentUser)) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.FORBIDDEN,
                "You can only edit events you created."
            );
        }
        if (!model.containsAttribute("eventRequest")) {
            model.addAttribute("eventRequest", eventService.toRequest(event));
        }
        model.addAttribute("pageTitle", "Edit Event");
        model.addAttribute("formAction", "/admin/events/" + id);
        return "admin/event-form";
    }

    @PostMapping("/events/{id}")
    public String updateEvent(
        @PathVariable Long id,
        @Valid @ModelAttribute EventRequest eventRequest,
        BindingResult bindingResult,
        @ModelAttribute("currentUser") User currentUser,
        Model model,
        RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Edit Event");
            model.addAttribute("formAction", "/admin/events/" + id);
            return "admin/event-form";
        }
        eventService.updateEventOwnedBy(id, eventRequest, currentUser);
        redirectAttributes.addFlashAttribute("success", "Event updated successfully.");
        return "redirect:/admin/dashboard";
    }

    @PostMapping("/events/{id}/delete")
    public String deleteEvent(
        @PathVariable Long id,
        @ModelAttribute("currentUser") User currentUser,
        RedirectAttributes redirectAttributes
    ) {
        eventService.deleteEventOwnedBy(id, currentUser);
        redirectAttributes.addFlashAttribute("success", "Event deleted successfully.");
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/registrations")
    public String registrations(Model model) {
        model.addAttribute("registrations", registrationService.findAllRegistrations());
        return "admin/registrations";
    }

    @GetMapping("/events/{id}/registrations")
    public String eventRegistrations(@PathVariable Long id, Model model) {
        Event event = eventService.getEvent(id);
        EventInsight insight = eventIntelligenceService.enrich(event, null, null);
        model.addAttribute("event", event);
        model.addAttribute("insight", insight);
        model.addAttribute("registrations", registrationService.findForEvent(id));
        return "admin/event-registrations";
    }
}
