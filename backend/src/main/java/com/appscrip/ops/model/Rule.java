package com.appscrip.ops.model;

import jakarta.persistence.*;

@Entity
@Table(name="rules")
public class Rule {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    private String name;
    private String eventType;
    private Double threshold;
    private Integer offlineMinutes;
    private boolean enabled=true;
    public Rule() {}
    public Long getId(){return id;} public String getName(){return name;}
    public String getEventType(){return eventType;} public Double getThreshold(){return threshold;}
    public Integer getOfflineMinutes(){return offlineMinutes;} public boolean isEnabled(){return enabled;}
    public void setName(String v){name=v;} public void setEventType(String v){eventType=v;}
    public void setThreshold(Double v){threshold=v;} public void setOfflineMinutes(Integer v){offlineMinutes=v;}
    public void setEnabled(boolean v){enabled=v;}
}
