package com.sparta.aper_chat_back.chat.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Value("${spring.rabbitmq.username}")
    private String rabbitMqUsername;

    @Value("${spring.rabbitmq.password}")
    private String rabbitMqPassword;

    @Value("${spring.rabbitmq.relay-host}")
    private String relayHost;

    private TaskScheduler messageBrokerTaskScheduler;

    @Autowired
    public void setMessageBrokerTaskScheduler(@Lazy TaskScheduler taskScheduler) {
        this.messageBrokerTaskScheduler = taskScheduler;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) { // 여기로 요청을 보내면, http -> ws로 업그레이드 됨.
        registry.addEndpoint("/ws/aper-chat")
                .setAllowedOriginPatterns("*") // TODO: have to change allowed origins
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) { // 함수 이름도 message broker 잖아. destinationPrefixes를 /pub으로 설정하면 routed to @MessageMapping 메소드로 라우팅 됨.
        registry.setPathMatcher(new AntPathMatcher(".")); // @MessageMapping의 경로를 .으로 구분하도록 설정
        registry.setApplicationDestinationPrefixes("/pub"); // /pub으로 시작하는 메시지는 @MessageMapping이 있는 메소드로 라우팅
        // STOMP messages whose destination header begins with /pub are routed to @MessageMapping methods in @Controller classes.
        // topic - 채팅방에 여러 명이 들어와 있고, 같은 메시지를 실시간으로 받아야 할 때 // queue - 특정 사용자에게만 메시지를 보내야 할 때 사용 1:1
        // user prefix는 특정 사용자에게 메시지를 보내기 위해 사용되며, /user/{username}/queue로 시작하는 메시지로 라우팅됨.
        // enableStompBrokerRelay는 Spring의 자체 메모리 브로커 대신, RabbitMQ 같은 외부 메시지 브로커로 메시지 위임.
        registry.enableStompBrokerRelay("/queue", "/topic", "/user" ) // 여기에서 뭘 쓸거냐 - message broker를 rabbitmq로 설정하는 과정, 내부 브로커 사용 안하고, 그 중 구독할 수 있는 경로가 /queue, /topic, /user 이렇게 되는 것.
                .setTaskScheduler(this.messageBrokerTaskScheduler) // heart beat 확인으로 유령 세션 정리 가능
                .setSystemHeartbeatReceiveInterval(10000) // 클라이언트가 서버로 하트비트를 보내는 주기 설정
                .setSystemHeartbeatSendInterval(20000) // 서버가 클라이언트로 하트비트를 보내는 주기 설정
                .setRelayHost(relayHost)
                .setRelayPort(61613)
                .setSystemLogin(rabbitMqUsername)
                .setSystemPasscode(rabbitMqPassword)
                .setClientLogin(rabbitMqUsername)
                .setClientPasscode(rabbitMqPassword)
                .setUserDestinationBroadcast("/topic/unresolved") // 유저를 해당 서버에서 찾을 수 없을 때, 해당 유저가 연결되어 있는 서버가 있는 지 찾아보는
                .setUserRegistryBroadcast("/topic/registry"); // 해당 유저가 어떤 서버에 연결되어 있는 지를 주기적으로 알려주는 브로드캐스트
    }
    /*
        이 중에서 registry.enableStompBrokerRelay에서 선택한 destinationPrefixes에 대해서 알아보자
        - /topic : 여러 사용자가 같은 주제(topic)을 구독하고 있는 경우, 모두에게 동일한 메시지 전송 / 용도 : 단체 채팅방     => 일반적인 채팅방에 사용
        - /queue : point-to-point 1:1 전송 메시지 , 메시지를 큐에 넣으면, 단 하나의 구독자가 그 메시지를 소비 / 용도 : 개인 알림, 1:1 쪽지, 서버 -> 클라이언트 단일 응답    => 알림 용도로 사용?
        - /user : 특정 사용자에게 직접 전송하는 특별한 경로 ex) /user/{username}/queue/... SimpMessagingTemplate.convertAndSendToUser() 사용 시, 이 경로로 전송됨.

     */


//    @Override
//    public boolean configureMessageConverters(List<MessageConverter> messageConverters) {
//        messageConverters.add(jacksonMessageConverter());
//        return false;
//    }
//
//    @Bean
//    public MappingJackson2MessageConverter jacksonMessageConverter() {
//        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
//        ObjectMapper objectMapper = new ObjectMapper();
//        objectMapper.registerModule(new JavaTimeModule());
//        objectMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
//        converter.setObjectMapper(objectMapper);
//        return converter;
//    }
}
