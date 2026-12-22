
package com.appscrip.ops.controller;

import com.appscrip.ops.service.OperationsService;
import com.appscrip.ops.model.Rule;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(originPatterns = {
    "http://localhost:5173",
    "https://*.vercel.app"
})
public class OperationsController {

    private final OperationsService service;

    public OperationsController(OperationsService service) {
        this.service = service;
    }

    @PostMapping("/devices")
    public Object register(@RequestBody Map<String, String> body) {
        return service.registerDevice(body);
    }

    @GetMapping("/devices")
    public Object devices() {
        return service.getDevices();
    }

    @PostMapping("/events")
    public Object ingest(@RequestBody Map<String, Object> body) {
        return service.ingest(body);
    }

    @GetMapping("/events")
    public Object events() {
        return service.getEvents();
    }

    @GetMapping("/rules")
    public Object rules() {
        return service.getRules();
    }

    @PostMapping("/rules")
    public Object createRule(@RequestBody Rule rule) {
        return service.createRule(rule);
    }

    @GetMapping("/incidents")
    public Object incidents() {
        return service.getIncidents();
    }

    @PatchMapping("/incidents/{id}/{action}")
    public Object update(@PathVariable Long id, @PathVariable String action) {
        return service.updateIncident(id, action);
    }

    @GetMapping("/stats")
    public Object stats() {
        return service.stats();
    }

    @GetMapping("/health")
    public Object health() {
        return Map.of(
            "status", "UP",
            "service", "appscrip-operations-platform"
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(org.springframework.http.HttpStatus.BAD_REQUEST)
    public Object badRequest(IllegalArgumentException ex) {
        return Map.of("error", ex.getMessage());
    }
}
