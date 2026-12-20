package com.appscrip.ops.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="events", uniqueConstraints=@UniqueConstraint(columnNames="eventId"))
public class EventRecord {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true) private String eventId;
    private String deviceId;
    private String eventType;
    private LocalDateTime eventTimestamp;
    private LocalDateTime receivedAt;
    @Column(columnDefinition="TEXT") private String payload;
    private String processingStatus;
    public EventRecord() {}
    public EventRecord(String eventId,String deviceId,String eventType,LocalDateTime eventTimestamp,String payload) {
        this.eventId=eventId; this.deviceId=deviceId; this.eventType=eventType;
        this.eventTimestamp=eventTimestamp; this.payload=payload; this.receivedAt=LocalDateTime.now();
        this.processingStatus="PROCESSED";
    }
    public Long getId(){return id;} public String getEventId(){return eventId;}
    public String getDeviceId(){return deviceId;} public String getEventType(){return eventType;}
    public LocalDateTime getEventTimestamp(){return eventTimestamp;} public LocalDateTime getReceivedAt(){return receivedAt;}
    public String getPayload(){return payload;} public String getProcessingStatus(){return processingStatus;}
}
