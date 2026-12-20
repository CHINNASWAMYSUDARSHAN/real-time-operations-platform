package com.appscrip.ops.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="devices")
public class Device {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(unique=true, nullable=false) private String deviceId;
    private String name;
    private String location;
    private String status = "OFFLINE";
    private LocalDateTime lastSeenAt;
    public Device() {}
    public Device(String deviceId, String name, String location) {
        this.deviceId=deviceId; this.name=name; this.location=location; this.status="OFFLINE";
    }
    public Long getId(){return id;} public String getDeviceId(){return deviceId;}
    public String getName(){return name;} public String getLocation(){return location;}
    public String getStatus(){return status;} public LocalDateTime getLastSeenAt(){return lastSeenAt;}
    public void setDeviceId(String v){deviceId=v;} public void setName(String v){name=v;}
    public void setLocation(String v){location=v;} public void setStatus(String v){status=v;}
    public void setLastSeenAt(LocalDateTime v){lastSeenAt=v;}
}
