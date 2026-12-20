package com.appscrip.ops.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="incidents")
public class Incident {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    private String deviceId;
    private Long ruleId;
    private String title;
    @Column(columnDefinition="TEXT") private String details;
    private String status="OPEN";
    private LocalDateTime createdAt=LocalDateTime.now();
    private LocalDateTime acknowledgedAt;
    private LocalDateTime resolvedAt;
    public Incident() {}
    public Incident(String deviceId,Long ruleId,String title,String details){
        this.deviceId=deviceId;this.ruleId=ruleId;this.title=title;this.details=details;
    }
    public Long getId(){return id;} public String getDeviceId(){return deviceId;}
    public Long getRuleId(){return ruleId;} public String getTitle(){return title;}
    public String getDetails(){return details;} public String getStatus(){return status;}
    public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getAcknowledgedAt(){return acknowledgedAt;}
    public LocalDateTime getResolvedAt(){return resolvedAt;}
    public void acknowledge(){if("OPEN".equals(status)){status="ACKNOWLEDGED";acknowledgedAt=LocalDateTime.now();}}
    public void resolve(){status="RESOLVED";resolvedAt=LocalDateTime.now();}
}
