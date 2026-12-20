package com.appscrip.simulator;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.*;
import java.time.LocalDateTime;
import java.util.*;
import java.nio.file.*;

public class DeviceSimulator {
 private static final String API="http://localhost:8080/api";
 private static final String DEVICE="DEVICE_101";
 private static final ObjectMapper mapper=new ObjectMapper();
 private static final HttpClient client=HttpClient.newHttpClient();
 private static final Path buffer=Path.of("offline-events.jsonl");

 public static void main(String[] args) throws Exception {
  register();
  Scanner scanner=new Scanner(System.in);
  while(true){
   System.out.println("\n1. Send normal reading\n2. Send high temperature (creates incident)\n3. Simulate offline buffering and replay\n4. Send duplicate event\n5. Exit");
   System.out.print("Choose: ");String choice=scanner.nextLine();
   if("1".equals(choice))sendEvent(25);
   else if("2".equals(choice))sendEvent(85);
   else if("3".equals(choice))offlineReplay();
   else if("4".equals(choice)){String id=UUID.randomUUID().toString();sendEvent(75,id);sendEvent(75,id);}
   else if("5".equals(choice))break;
   else System.out.println("Invalid choice");
  }
 }
 static void register() throws Exception {
  Map<String,Object> body=Map.of("deviceId",DEVICE,"name","Temperature Sensor 101","location","Bengaluru");
  post("/devices",body);System.out.println("Device registered: "+DEVICE);
 }
 static Map<String,Object> event(double temperature,String id){
  return Map.of("eventId",id,"deviceId",DEVICE,"eventType","TEMPERATURE",
    "timestamp",LocalDateTime.now().toString(),"payload",Map.of("temperature",temperature));
 }
 static void sendEvent(double temp) throws Exception {sendEvent(temp,UUID.randomUUID().toString());}
 static void sendEvent(double temp,String id) throws Exception {
  Map<String,Object> e=event(temp,id);post("/events",e);System.out.println("Sent "+id+" temperature="+temp);
 }
 static void offlineReplay() throws Exception {
  List<Map<String,Object>> queued=new ArrayList<>();
  queued.add(event(29,UUID.randomUUID().toString()));
  queued.add(event(31,UUID.randomUUID().toString()));
  queued.add(event(88,UUID.randomUUID().toString()));
  List<String> lines=new ArrayList<>();
  for(Map<String,Object> e:queued)lines.add(mapper.writeValueAsString(e));
  Files.write(buffer,lines);
  System.out.println("Device offline: 3 events saved to "+buffer.toAbsolutePath());
  Thread.sleep(3000);
  System.out.println("Reconnected. Replaying buffered events...");
  for(String line:Files.readAllLines(buffer)){
   Map<String,Object> e=mapper.readValue(line,Map.class);post("/events",e);
  }
  Files.deleteIfExists(buffer);System.out.println("Replay complete; local buffer cleared.");
 }
 static void post(String path,Object body) throws Exception {
  String json=mapper.writeValueAsString(body);
  HttpRequest request=HttpRequest.newBuilder(URI.create(API+path))
   .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build();
  HttpResponse<String> response=client.send(request,HttpResponse.BodyHandlers.ofString());
  System.out.println("HTTP "+response.statusCode()+" "+response.body());
  if(response.statusCode()>=400)throw new RuntimeException("API request failed");
 }
}
