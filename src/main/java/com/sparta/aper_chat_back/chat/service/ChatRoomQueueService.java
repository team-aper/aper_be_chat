package com.sparta.aper_chat_back.chat.service;


import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitAdmin;

import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

@Service
public class ChatRoomQueueService {
    
    private final RabbitAdmin rabbitAdmin;
    private final TopicExchange chatExchange;

    private final ConcurrentHashMap<String, String> createdQueues = new ConcurrentHashMap<>();
    
    public ChatRoomQueueService(RabbitAdmin rabbitAdmin, 
                               TopicExchange exchange) {
        this.rabbitAdmin = rabbitAdmin;
        this.chatExchange = exchange;
    }
    
    /**
     * 채팅방별 큐를 생성하고 바인딩
     * @param chatRoomId 채팅방 ID
     * @return 생성된 큐 이름
     */
    public String createChatRoomQueue(String chatRoomId) {
        String queueName = "chat.room." + chatRoomId + ".queue";
        String routingKey = "chat.room." + chatRoomId;
        
        // 이미 생성된 큐인지 확인
        if (createdQueues.containsKey(chatRoomId)) {
            return createdQueues.get(chatRoomId);
        }
        
        try {
            // 큐 생성 (durable=true, exclusive=false, autoDelete=false)
            Queue queue = QueueBuilder.durable(queueName).build();
            rabbitAdmin.declareQueue(queue);
            
            // 바인딩 생성
            Binding binding = BindingBuilder
                    .bind(queue)
                    .to(chatExchange)
                    .with(routingKey);
            rabbitAdmin.declareBinding(binding);
            
            // 생성된 큐 정보 저장
            createdQueues.put(chatRoomId, queueName);
            
            System.out.println("Created queue: " + queueName + " with routing key: " + routingKey);
            return queueName;
            
        } catch (Exception e) {
            System.err.println("Failed to create queue for chat room: " + chatRoomId + ", error: " + e.getMessage());
            throw new RuntimeException("Queue creation failed", e);
        }
    }
    
    /**
     * 채팅방 큐 삭제
     * @param chatRoomId 채팅방 ID
     */
    public void deleteChatRoomQueue(String chatRoomId) {
        String queueName = createdQueues.get(chatRoomId);
        if (queueName != null) {
            try {
                rabbitAdmin.deleteQueue(queueName);
                createdQueues.remove(chatRoomId);
                System.out.println("Deleted queue: " + queueName);
            } catch (Exception e) {
                System.err.println("Failed to delete queue: " + queueName + ", error: " + e.getMessage());
            }
        }
    }
    
    /**
     * 채팅방의 큐 이름 반환
     * @param chatRoomId 채팅방 ID
     * @return 큐 이름 (없으면 새로 생성)
     */
    public String getQueueName(String chatRoomId) {
        return createdQueues.computeIfAbsent(chatRoomId, this::createChatRoomQueue);
    }
    
    /**
     * 채팅방의 라우팅 키 반환
     * @param chatRoomId 채팅방 ID
     * @return 라우팅 키
     */
    public String getRoutingKey(String chatRoomId) {
        return "chat.room." + chatRoomId;
    }
}