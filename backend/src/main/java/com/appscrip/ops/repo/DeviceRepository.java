package com.appscrip.ops.repo;
import com.appscrip.ops.model.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface DeviceRepository extends JpaRepository<Device,Long> { Optional<Device> findByDeviceId(String deviceId); }
