package com.sparta.aper_chat_back.chat.controller;

import com.sparta.aper_chat_back.chat.dto.MessageDto;
import com.sparta.aper_chat_back.chat.service.ChatService;
import com.sparta.aper_chat_back.chat.service.MainChatService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.cglib.core.Local;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.time.LocalDateTime;

@Controller
public class StompRabbitController {

    private final RabbitTemplate template;
    private final SimpMessagingTemplate simpMessagingTemplate;

    private final static String CHAT_EXCHANGE_NAME = "chat.exchange"; // will be used when the other not joined
    private final static String CHAT_QUEUE_NAME = "chat.queue";
    private final ChatService chatService;


    public StompRabbitController(RabbitTemplate template, SimpMessagingTemplate simpMessagingTemplate, ChatService chatService) {
        this.template = template;
        this.simpMessagingTemplate = simpMessagingTemplate;
        this.chatService = chatService;
    }

    @MessageMapping("chat.enter.{chatRoomId}")
    public void enter(MessageDto chat, @DestinationVariable Long chatRoomId) {
        String sysMsg = "입장하셨습니다.";
        MessageDto updatedChat = new MessageDto(
                chat.chatRoomId(),
                sysMsg,
                chat.memberId(),
                chat.sysNum(),
                LocalDateTime.now()
        );
        template.convertAndSend(CHAT_EXCHANGE_NAME, "room." + chatRoomId, updatedChat);
        // routingKey를 보고 어떤 큐에 메시지를 넣을 것인가 결정. 현재는 BindingBuilder.bind(queue).to(exchange).with("room.*"); 로 설정되어 있어서
        // room.*에 해당하는 메시지는 chat.queue에 저장.
    }

    @MessageMapping("chat.message.{chatRoomId}")
    public void send(MessageDto chat, @DestinationVariable Long chatRoomId) {
        MessageDto updatedChat = new MessageDto(
                chat.chatRoomId(),
                chat.content(),
                chat.memberId(),
                chat.sysNum(),
                LocalDateTime.now()
        );
        chatService.saveMessage(updatedChat) // saveMessage의 반환 타입이 Mono, Flux 이므로,
                .doOnSuccess(savedMessage -> {
                    template.convertAndSend(CHAT_EXCHANGE_NAME, "room." + chatRoomId, updatedChat);
                })
                .subscribe(); // Reactive 방식으로 메시지를 저장하고, 성공적으로 저장되면 RabbitMQ로 메시지를 전송합니다.
    }

    @RabbitListener(queues = CHAT_QUEUE_NAME) // 이렇게 적어야지 convertAndSend 해서 exchange를 통해서 queue에 저장되었던 게 꺼내와 질 수 있는건가
    public void receive(MessageDto msg) {
        System.out.println("received : " + msg.content());
        simpMessagingTemplate.convertAndSend("/topic/room." + msg.chatRoomId(), msg);
    }
}
