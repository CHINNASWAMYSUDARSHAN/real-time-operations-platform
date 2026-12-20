package com.appscrip.ops.repo;
import com.appscrip.ops.model.EventRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface EventRepository extends JpaRepository<EventRecord,Long> {
 boolean existsByEventId(String eventId);
 List<EventRecord> findTop100ByOrderByReceivedAtDesc();
}
