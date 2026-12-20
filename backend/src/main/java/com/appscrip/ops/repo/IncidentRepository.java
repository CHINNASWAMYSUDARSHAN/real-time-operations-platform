package com.appscrip.ops.repo;
import com.appscrip.ops.model.Incident;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface IncidentRepository extends JpaRepository<Incident,Long> {
 List<Incident> findTop100ByOrderByCreatedAtDesc();
 boolean existsByDeviceIdAndRuleIdAndStatusIn(String deviceId,Long ruleId,List<String> statuses);
}
