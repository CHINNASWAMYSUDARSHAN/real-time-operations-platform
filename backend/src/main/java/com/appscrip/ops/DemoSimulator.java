
package com.appscrip.ops;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.appscrip.ops.service.OperationsService;

@Component
public class DemoSimulator {

    private final OperationsService operationsService;

    private final AtomicInteger counter = new AtomicInteger(0);

    public DemoSimulator(OperationsService operationsService) {
        this.operationsService = operationsService;
    }

    @Scheduled(fixedDelay = 20000)
    public void generateDeviceEvents() {

        try {
            int count = counter.incrementAndGet();

            double temperature = (count % 2 == 1) ? 85.0 : 28.0;

            Map<String, Object> event = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "deviceId", "DEVICE_101",
                "eventType", "TEMPERATURE",
                "timestamp", LocalDateTime.now().toString(),
                "payload", Map.of("temperature", temperature)
            );

            operationsService.ingest(event);

            System.out.println(
                "Demo Simulator: Temperature = " + temperature
            );

        } catch (Exception e) {
            System.err.println("Simulator error: " + e.getMessage());
        }
    }
}