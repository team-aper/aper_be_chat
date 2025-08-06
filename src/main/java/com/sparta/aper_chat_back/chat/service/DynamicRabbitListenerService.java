package com.sparta.aper_chat_back.chat.service;

import com.sparta.aper_chat_back.chat.dto.MessageDto;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;


import org.springframework.amqp.rabbit.listener.SimpleMessageListenerContainer;
import org.springframework.amqp.rabbit.listener.adapter.MessageListenerAdapter;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

@Service
public class DynamicRabbitListenerService {
    

    private final SimpMessagingTemplate simpMessagingTemplate;
    private final ConnectionFactory connectionFactory;
    private final ConcurrentHashMap<String, SimpleMessageListenerContainer> activeListeners = new ConcurrentHashMap<>();
    
    public DynamicRabbitListenerService(SimpMessagingTemplate simpMessagingTemplate,
                                       ConnectionFactory connectionFactory) {
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.connectionFactory = connectionFactory;
    }
    
    /**
     * 채팅방별 RabbitListener 생성
     * @param chatRoomId 채팅방 ID
     * @param queueName 큐 이름
     */
    public void createChatRoomListener(String chatRoomId, String queueName) {
        String listenerId = "chat-room-" + chatRoomId;
        
        // 이미 리스너가 존재하는지 확인
        if (activeListeners.containsKey(listenerId)) {
            return;
        }
        
        try {
            // 메시지 리스너 어댑터 생성
            MessageListenerAdapter listenerAdapter = new MessageListenerAdapter(this, "receiveMessage");
            
            // 컨테이너 생성 및 설정
            SimpleMessageListenerContainer container = new SimpleMessageListenerContainer();
            container.setConnectionFactory(connectionFactory);
            container.setQueueNames(queueName);
            container.setMessageListener(listenerAdapter);
            container.setListenerId(listenerId);
            
            // 컨테이너 시작
            container.start();
            
            // 활성 리스너 목록에 추가
            activeListeners.put(listenerId, container);
            
            System.out.println("Created listener for chat room: " + chatRoomId + " on queue: " + queueName);
            
        } catch (Exception e) {
            System.err.println("Failed to create listener for chat room: " + chatRoomId + ", error: " + e.getMessage());
        }
    }
    
    /**
     * 메시지 수신 처리
     * @param messageDto 수신된 메시지
     */
    public void receiveMessage(MessageDto messageDto) {
        System.out.println("Received message for room " + messageDto.chatRoomId() + ": " + messageDto.content());
        
        // WebSocket을 통해 클라이언트에게 메시지 전송
        simpMessagingTemplate.convertAndSend("/topic/room." + messageDto.chatRoomId(), messageDto);
    }
    
    /**
     * 채팅방 리스너 제거
     * @param chatRoomId 채팅방 ID
     */
    public void removeChatRoomListener(String chatRoomId) {
        String listenerId = "chat-room-" + chatRoomId;
        SimpleMessageListenerContainer container = activeListeners.remove(listenerId);
        
        if (container != null) {
            try {
                container.stop();
                System.out.println("Removed listener for chat room: " + chatRoomId);
            } catch (Exception e) {
                System.err.println("Failed to stop listener for chat room: " + chatRoomId + ", error: " + e.getMessage());
            }
        }
    }
}