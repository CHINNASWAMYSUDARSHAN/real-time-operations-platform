package com.appscrip.ops.config;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;
@Component
public class UpdateWebSocketHandler extends TextWebSocketHandler {
 private final Set<WebSocketSession> sessions=new CopyOnWriteArraySet<>();
 @Override public void afterConnectionEstablished(WebSocketSession s){sessions.add(s);}
 @Override public void afterConnectionClosed(WebSocketSession s,CloseStatus status){sessions.remove(s);}
 public void broadcast(String message){
   for(WebSocketSession s:sessions) if(s.isOpen()) try{s.sendMessage(new TextMessage(message));}
   catch(Exception ex){sessions.remove(s);}
 }
}
