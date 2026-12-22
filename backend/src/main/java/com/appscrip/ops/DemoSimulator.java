
package com.appscrip.ops;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.appscrip.ops.model.Device;
import com.appscrip.ops.service.OperationsService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class DemoSimulator {

    private final OperationsService operationsService;
    private final ObjectMapper mapper;

    private final Map<String, DeviceState> deviceStates = new HashMap<>();

    private static final Path BUFFER_DIRECTORY =
            Path.of("simulator-buffer");

    private static final int ONLINE_TICKS = 9;
    private static final int OFFLINE_TICKS = 9;

    public DemoSimulator(
            OperationsService operationsService,
            ObjectMapper mapper) {

        this.operationsService = operationsService;
        this.mapper = mapper;
    }

    @Scheduled(fixedDelay = 20000)
    public void simulateDevices() {

        List<Device> devices = operationsService.getDevices();

        for (Device device : devices) {

            try {
                String deviceId = device.getDeviceId();

                DeviceState state = deviceStates.computeIfAbsent(
                        deviceId, id -> new DeviceState()
                );

                if (!state.disconnected) {

                    if (state.onlineTicks >= ONLINE_TICKS) {

                        state.disconnected = true;
                        state.offlineTicks = 0;

                        System.out.println(
                                "SIMULATOR: " + deviceId
                                + " disconnected."
                        );

                    } else {

                        double temperature =
                                (state.counter++ % 2 == 0)
                                ? 85.0 : 28.0;

                        Map<String, Object> event =
                                createEvent(deviceId, temperature);

                        operationsService.ingest(event);

                        state.onlineTicks++;

                        System.out.println(
                                "SIMULATOR: " + deviceId
                                + " ONLINE, temperature = "
                                + temperature
                        );
                    }

                } else {

                    double temperature =
                            (state.counter++ % 2 == 0)
                            ? 85.0 : 28.0;

                    Map<String, Object> event =
                            createEvent(deviceId, temperature);

                    saveBufferedEvent(deviceId, event);

                    state.offlineTicks++;

                    System.out.println(
                            "SIMULATOR: " + deviceId
                            + " OFFLINE, event buffered."
                    );

                    if (state.offlineTicks >= OFFLINE_TICKS) {

                        System.out.println(
                                "SIMULATOR: " + deviceId
                                + " reconnecting. Replaying events."
                        );

                        replayBufferedEvents(deviceId);

                        Map<String, Object> freshEvent =
                                createEvent(deviceId, 28.0);

                        operationsService.ingest(freshEvent);

                        state.disconnected = false;
                        state.onlineTicks = 0;
                        state.offlineTicks = 0;

                        System.out.println(
                                "SIMULATOR: " + deviceId
                                + " reconnected and ONLINE."
                        );
                    }
                }

            } catch (Exception e) {

                System.err.println(
                        "SIMULATOR ERROR for "
                        + device.getDeviceId()
                        + ": " + e.getMessage()
                );
            }
        }
    }

    private Map<String, Object> createEvent(
            String deviceId, double temperature) {

        return Map.of(
                "eventId", UUID.randomUUID().toString(),
                "deviceId", deviceId,
                "eventType", "TEMPERATURE",
                "timestamp", LocalDateTime.now().toString(),
                "payload", Map.of("temperature", temperature)
        );
    }

    private Path getBufferFile(String deviceId) {

        String safeId = deviceId.replaceAll(
                "[^a-zA-Z0-9._-]", "_"
        );

        return BUFFER_DIRECTORY.resolve(safeId + ".jsonl");
    }

    private void saveBufferedEvent(
            String deviceId,
            Map<String, Object> event) throws Exception {

        Files.createDirectories(BUFFER_DIRECTORY);

        String json = mapper.writeValueAsString(event)
                + System.lineSeparator();

        Files.writeString(
                getBufferFile(deviceId),
                json,
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND
        );
    }

    private void replayBufferedEvents(
            String deviceId) throws Exception {

        Path file = getBufferFile(deviceId);

        if (!Files.exists(file)) {
            return;
        }

        List<String> lines = Files.readAllLines(file);

        List<Map<String, Object>> bufferedEvents =
                new ArrayList<>();

        for (String line : lines) {

            if (!line.isBlank()) {

                Map<String, Object> event = mapper.readValue(
                        line,
                        new TypeReference<Map<String, Object>>() {}
                );

                bufferedEvents.add(event);
            }
        }

        // Replay in reverse order to demonstrate
        // out-of-order event delivery.
        Collections.reverse(bufferedEvents);

        for (int i = 0; i < bufferedEvents.size(); i++) {

            Map<String, Object> event = bufferedEvents.get(i);

            operationsService.ingest(event);

            // Send the first replayed event again
            // to demonstrate duplicate detection.
            if (i == 0) {
                operationsService.ingest(event);
            }
        }

        // Clear the buffer only after successful replay.
        Files.deleteIfExists(file);

        System.out.println(
                "SIMULATOR: " + deviceId
                + " replayed " + bufferedEvents.size()
                + " buffered events."
        );
    }

    private static class DeviceState {

        private int counter = 0;
        private int onlineTicks = 0;
        private int offlineTicks = 0;
        private boolean disconnected = false;
    }
}
