package com.campusiq.repository;

import com.campusiq.entity.InteractionLog;
import com.campusiq.entity.InteractionType;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InteractionLogRepository extends JpaRepository<InteractionLog, Long> {

    @Query("select l.event.id, count(l.id) from InteractionLog l where l.type = :type group by l.event.id")
    List<Object[]> countByTypeGrouped(@Param("type") InteractionType type);

    @Query("select l.event.id, count(l.id) from InteractionLog l where l.createdAt >= :since group by l.event.id")
    List<Object[]> countRecentInteractionsByEvent(@Param("since") LocalDateTime since);

    @Query("select l.event.id, count(l.id) from InteractionLog l where l.user.id = :userId group by l.event.id")
    List<Object[]> countByUserGrouped(@Param("userId") Long userId);

    @Query("select l.event.id, count(l.id) from InteractionLog l where l.user.id = :userId and l.type = :type group by l.event.id")
    List<Object[]> countByUserAndTypeGrouped(@Param("userId") Long userId, @Param("type") InteractionType type);

    void deleteByEventId(Long eventId);
}
