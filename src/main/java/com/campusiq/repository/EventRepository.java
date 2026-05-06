package com.campusiq.repository;

import com.campusiq.entity.Event;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findAllByOrderByEventDateAscEventTimeAsc();

    List<Event> findByTitleContainingIgnoreCaseOrDepartmentContainingIgnoreCaseOrderByEventDateAscEventTimeAsc(
        String title,
        String department
    );

    long countByEventDateGreaterThanEqual(java.time.LocalDate date);

    long countByEventDateBefore(java.time.LocalDate date);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id = :id")
    Optional<Event> findLockedById(@Param("id") Long id);
}
