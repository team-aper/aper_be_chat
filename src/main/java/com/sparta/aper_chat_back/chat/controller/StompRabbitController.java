package com.sparta.aper_chat_back.chat.controller;

import com.sparta.aper_chat_back.chat.dto.MessageDto;
import com.sparta.aper_chat_back.chat.service.ChatService;
import com.sparta.aper_chat_back.chat.service.ChatRoomQueueService;
import com.sparta.aper_chat_back.chat.service.DynamicRabbitListenerService;


import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;

import org.springframework.stereotype.Controller;

import java.time.LocalDateTime;

@Controller
public class StompRabbitController {

    private final RabbitTemplate template;

    private final ChatService chatService;
    private final ChatRoomQueueService chatRoomQueueService;
    private final DynamicRabbitListenerService dynamicRabbitListenerService;

    private final static String CHAT_EXCHANGE_NAME = "chat.exchange";

    public StompRabbitController(RabbitTemplate template, 
                                ChatService chatService,
                                ChatRoomQueueService chatRoomQueueService,
                                DynamicRabbitListenerService dynamicRabbitListenerService) {
        this.template = template;
        this.chatService = chatService;
        this.chatRoomQueueService = chatRoomQueueService;
        this.dynamicRabbitListenerService = dynamicRabbitListenerService;
    }

    @MessageMapping("chat.enter.{chatRoomId}")
    public void enter(MessageDto chat, @DestinationVariable Long chatRoomId) {
        String chatRoomIdStr = String.valueOf(chatRoomId);
        
        // 채팅방별 큐 생성 및 리스너 등록
        String queueName = chatRoomQueueService.createChatRoomQueue(chatRoomIdStr);
        dynamicRabbitListenerService.createChatRoomListener(chatRoomIdStr, queueName);
        
        String sysMsg = "입장하셨습니다.";
        MessageDto updatedChat = new MessageDto(
                chat.chatRoomId(),
                sysMsg,
                chat.memberId(),
                chat.sysNum(),
                LocalDateTime.now()
        );
        
        // 채팅방별 라우팅 키로 메시지 전송
        String routingKey = chatRoomQueueService.getRoutingKey(chatRoomIdStr);
        template.convertAndSend(CHAT_EXCHANGE_NAME, routingKey, updatedChat);
    }

    @MessageMapping("chat.message.{chatRoomId}")
    public void send(MessageDto chat, @DestinationVariable Long chatRoomId) {
        String chatRoomIdStr = String.valueOf(chatRoomId);
        
        // 채팅방별 큐가 존재하는지 확인하고 없으면 생성
        String queueName = chatRoomQueueService.getQueueName(chatRoomIdStr);
        dynamicRabbitListenerService.createChatRoomListener(chatRoomIdStr, queueName);
        
        MessageDto updatedChat = new MessageDto(
                chat.chatRoomId(),
                chat.content(),
                chat.memberId(),
                chat.sysNum(),
                LocalDateTime.now()
        );
        
        chatService.saveMessage(updatedChat) // saveMessage의 반환 타입이 Mono, Flux 이므로,
                .doOnSuccess(savedMessage -> {
                    // 채팅방별 라우팅 키로 메시지 전송
                    String routingKey = chatRoomQueueService.getRoutingKey(chatRoomIdStr);
                    template.convertAndSend(CHAT_EXCHANGE_NAME, routingKey, updatedChat);
                })
                .subscribe(); // Reactive 방식으로 메시지를 저장하고, 성공적으로 저장되면 RabbitMQ로 메시지를 전송합니다.
    }

    // 기존의 정적 RabbitListener는 제거하고, 동적 리스너를 사용합니다.
    // DynamicRabbitListenerService에서 메시지를 처리합니다.
}
