package com.campusiq.service;

import com.campusiq.dto.CampusIqScore;
import com.campusiq.entity.Registration;
import com.campusiq.entity.User;
import com.campusiq.repository.RegistrationRepository;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CampusIqScoreService {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final RegistrationRepository registrationRepository;

    public CampusIqScoreService(RegistrationRepository registrationRepository) {
        this.registrationRepository = registrationRepository;
    }

    @Transactional(readOnly = true)
    public CampusIqScore calculateFor(User user) {
        if (user == null || user.getId() == null) {
            return new CampusIqScore(0, "Beginner", 0, 0, 0);
        }

        List<Registration> registrations = registrationRepository.findByUserId(user.getId());
        long participationCount = registrations.size();
        long diversityCount = registrations.stream()
            .map(registration -> registration.getEvent().getDepartment())
            .filter(department -> department != null && !department.isBlank())
            .map(department -> department.trim().toLowerCase(Locale.ROOT))
            .distinct()
            .count();
        Set<String> activeMonths = registrations.stream()
            .filter(registration -> registration.getRegisteredAt() != null)
            .map(registration -> registration.getRegisteredAt().format(MONTH_FORMATTER))
            .collect(Collectors.toSet());
        long consistencyCount = activeMonths.size();

        int score = Math.min(100,
            (int) Math.min(45, participationCount * 12)
                + (int) Math.min(30, diversityCount * 10)
                + (int) Math.min(25, consistencyCount * 8)
        );
        return new CampusIqScore(score, levelFor(score), participationCount, diversityCount, consistencyCount);
    }

    private String levelFor(int score) {
        if (score >= 70) {
            return "Elite";
        }
        if (score >= 35) {
            return "Active";
        }
        return "Beginner";
    }
}
