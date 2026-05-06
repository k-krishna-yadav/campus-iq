package com.campusiq.repository;

import com.campusiq.entity.Event;
import com.campusiq.entity.Registration;
import com.campusiq.entity.User;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    boolean existsByUserAndEvent(User user, Event event);

    boolean existsByUserIdAndEventId(Long userId, Long eventId);

    Optional<Registration> findByUserIdAndEventId(Long userId, Long eventId);

    long countByEvent(Event event);

    long countByEventId(Long eventId);

    long countByUser(User user);

    long countByUserId(Long userId);

    @EntityGraph(attributePaths = {"event"})
    List<Registration> findByUser(User user);

    @EntityGraph(attributePaths = {"event"})
    List<Registration> findByUserOrderByRegisteredAtDesc(User user);

    @EntityGraph(attributePaths = {"event"})
    List<Registration> findByUserId(Long userId);

    @EntityGraph(attributePaths = {"event"})
    List<Registration> findByUserIdOrderByRegisteredAtDesc(Long userId);

    @EntityGraph(attributePaths = {"user", "event"})
    List<Registration> findByEventIdOrderByRegisteredAtDesc(Long eventId);

    @EntityGraph(attributePaths = {"user", "event"})
    List<Registration> findAllByOrderByRegisteredAtDesc();

    @Query("select r.event.id, count(r.id) from Registration r group by r.event.id")
    List<Object[]> countRegistrationsByEvent();

    @Query("select r.event.id, count(r.id) from Registration r where r.registeredAt >= :since group by r.event.id")
    List<Object[]> countRecentRegistrationsByEvent(@Param("since") LocalDateTime since);

    @Query("select distinct r.event.id from Registration r where r.user.id = :userId")
    List<Long> findEventIdsByUserId(@Param("userId") Long userId);

    void deleteByEventId(Long eventId);
}
