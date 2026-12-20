
package com.appscrip.ops.service;

import com.appscrip.ops.model.*;
import com.appscrip.ops.repo.*;
import com.appscrip.ops.config.UpdateWebSocketHandler;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class OperationsService {

    private final DeviceRepository devices;
    private final EventRepository events;
    private final RuleRepository rules;
    private final IncidentRepository incidents;

    private final UpdateWebSocketHandler socket;
    private final ObjectMapper mapper;

    public OperationsService(
            DeviceRepository d,
            EventRepository e,
            RuleRepository r,
            IncidentRepository i,
            UpdateWebSocketHandler s,
            ObjectMapper mapper) {

        devices = d;
        events = e;
        rules = r;
        incidents = i;
        socket = s;
        this.mapper = mapper;
    }

    public Device registerDevice(Map<String, String> body) {

        String id = body.get("deviceId");

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("deviceId is required");
        }

        Device d = devices.findByDeviceId(id)
                .orElse(new Device(
                        id,
                        body.getOrDefault("name", id),
                        body.getOrDefault("location", "Unknown")
                ));

        d.setName(body.getOrDefault("name", d.getName()));
        d.setLocation(body.getOrDefault("location", d.getLocation()));

        return devices.save(d);
    }

    @Transactional
    public Map<String, Object> ingest(Map<String, Object> body) {

        String eventId = String.valueOf(
                body.getOrDefault("eventId", "")
        );

        String deviceId = String.valueOf(
                body.getOrDefault("deviceId", "")
        );

        String eventType = String.valueOf(
                body.getOrDefault("eventType", "")
        );

        if (eventId.isBlank() ||
                deviceId.isBlank() ||
                eventType.isBlank()) {

            throw new IllegalArgumentException(
                    "eventId, deviceId and eventType are required"
            );
        }

        if (events.existsByEventId(eventId)) {
            return Map.of(
                    "message", "Duplicate event ignored",
                    "duplicate", true
            );
        }

        Device device = devices.findByDeviceId(deviceId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Device is not registered: " + deviceId
                        )
                );

        LocalDateTime timestamp = LocalDateTime.parse(
                String.valueOf(body.get("timestamp"))
        );

        Object payload = body.getOrDefault("payload", Map.of());

        EventRecord event = new EventRecord(
                eventId,
                deviceId,
                eventType,
                timestamp,
                payload.toString()
        );

        events.save(event);

        if (device.getLastSeenAt() == null ||
                timestamp.isAfter(device.getLastSeenAt())) {

            device.setLastSeenAt(timestamp);
            device.setStatus("ONLINE");
            devices.save(device);
        }

        for (Rule rule : rules.findByEnabledTrue()) {

            if (rule.getEventType() != null &&
                    rule.getEventType().equalsIgnoreCase(eventType) &&
                    rule.getThreshold() != null) {

                Double value = extractNumber(payload);

                if (value != null && value > rule.getThreshold()) {

                    if (!incidents.existsByDeviceIdAndRuleIdAndStatusIn(
                            deviceId,
                            rule.getId(),
                            List.of("OPEN", "ACKNOWLEDGED")
                    )) {

                        Incident inc = incidents.save(
                                new Incident(
                                        deviceId,
                                        rule.getId(),
                                        rule.getName(),
                                        "Value " + value +
                                        " exceeded threshold " +
                                        rule.getThreshold() +
                                        "; event " + eventId
                                )
                        );

                        broadcast("INCIDENT_CREATED", inc);
                    }
                }
            }
        }

        broadcast("EVENT_RECEIVED", event);

        return Map.of(
                "message", "Event accepted",
                "duplicate", false
        );
    }

    private Double extractNumber(Object payload) {

        try {
            if (payload instanceof Map<?, ?> map) {

                for (Object v : map.values()) {
                    if (v instanceof Number n) {
                        return n.doubleValue();
                    }
                }
            }

            if (payload instanceof Number n) {
                return n.doubleValue();
            }

        } catch (Exception ignored) {
        }

        return null;
    }

    private void broadcast(String type, Object data) {

        try {
            socket.broadcast(
                    mapper.writeValueAsString(
                            Map.of(
                                    "type", type,
                                    "data", data
                            )
                    )
            );

        } catch (Exception ex) {
            System.err.println(
                    "WebSocket broadcast failed: " + ex.getMessage()
            );
        }
    }

    public List<Device> getDevices() {
        return devices.findAll();
    }

    public List<EventRecord> getEvents() {
        return events.findTop100ByOrderByReceivedAtDesc();
    }

    public List<Rule> getRules() {
        return rules.findAll();
    }

    public Rule createRule(Rule rule) {
        return rules.save(rule);
    }

    public List<Incident> getIncidents() {
        return incidents.findTop100ByOrderByCreatedAtDesc();
    }

    public Incident updateIncident(Long id, String action) {

        Incident i = incidents.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Incident not found")
                );

        if ("acknowledge".equals(action)) {
            i.acknowledge();

        } else if ("resolve".equals(action)) {
            i.resolve();

        } else {
            throw new IllegalArgumentException(
                    "Action must be acknowledge or resolve"
            );
        }

        Incident saved = incidents.save(i);

        broadcast("INCIDENT_UPDATED", saved);

        return saved;
    }

    public Map<String, Object> stats() {

        List<Device> all = devices.findAll();

        long online = all.stream()
                .filter(d -> "ONLINE".equals(d.getStatus()))
                .count();

        long open = incidents.findAll().stream()
                .filter(i -> !"RESOLVED".equals(i.getStatus()))
                .count();

        return Map.of(
                "totalDevices", all.size(),
                "onlineDevices", online,
                "offlineDevices", all.size() - online,
                "activeIncidents", open
        );
    }

    @Scheduled(fixedDelay = 15000)
    public void markOffline() {

        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(2);

        for (Device d : devices.findAll()) {

            if (d.getLastSeenAt() != null &&
                    d.getLastSeenAt().isBefore(cutoff) &&
                    "ONLINE".equals(d.getStatus())) {

                d.setStatus("OFFLINE");
                devices.save(d);
            }
        }
    }
}
