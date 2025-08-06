package com.sparta.aper_chat_back.chat.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sparta.aper_chat_back.chat.controller.StompRabbitController;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.listener.adapter.MessageListenerAdapter;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit // rabbitmq enable 설정- TODO: implements해서 override 해서 사용하는 방식은 없는 것인가 - x
// 해당 어노테이션 사용하면 Spring Framework에서 RabbitMQ 메시징 기능을 활성 화 및 설정 가능
public class RabbitConfig {

    @Value("${local.rabbitmq.username}")
    private String rabbitMqUsername;

    @Value("${local.rabbitmq.password}")
    private String rabbitMqPassword;
    
    public static final String CHAT_EXCHANGE_NAME = "chat.exchange";
    
    @Bean // exchange 생성
    public TopicExchange exchange() {
        return new TopicExchange(CHAT_EXCHANGE_NAME); // topic exchange 선택
    }
    
    // RabbitAdming은 Spring에서 제공하는 RabbitMQ 관리 도구. 자동으로 큐, 익스체인지, 바인딩 등을 애플리케이션 시작 시점에 등록.
    @Bean // RabbitAdmin을 통해 동적으로 큐와 바인딩 생성
    public RabbitAdmin rabbitAdmin() {
        return new RabbitAdmin(connectionFactory()); // ConnectionFactory를 통해 TCP 연결을 생성하고, RabbitAdmin은 이를 통해 큐, 익스체인지, 바인딩 등을 관리
    }
    
    @Bean
    public org.springframework.amqp.rabbit.connection.ConnectionFactory connectionFactory() {
        org.springframework.amqp.rabbit.connection.CachingConnectionFactory factory = 
            new org.springframework.amqp.rabbit.connection.CachingConnectionFactory();
        factory.setHost("localhost"); // TODO : RabbitMQ 서버 주소
        factory.setUsername(rabbitMqUsername);
        factory.setPassword(rabbitMqPassword);
        return factory;
    }

//    @Bean
//    public RabbitTemplate rabbitTemplate() {
//        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory());
//        rabbitTemplate.setMessageConverter(jsonMessageConverter());
//        rabbitTemplate.setRoutingKey(CHAT_QUEUE_NAME);
//        return rabbitTemplate;
//    }

//    @Bean
//    public SimpleMessageListenerContainer container(MessageListenerAdapter listenerAdapter) {
//        SimpleMessageListenerContainer containers = new SimpleMessageListenerContainer();
//        containers.setConnectionFactory(connectionFactory());
//        containers.setQueueNames(CHAT_QUEUE_NAME);
//        containers.setMessageListener(listenerAdapter); //containers.setMessageListener(null); 이라고 설정했더니 에러가 남.
//        return containers;
//    }

    @Bean// MessageListenerAdapter는 RabbitMQ에서 메시지를 수신할 때 사용할 리스너를 설정합니다.
    // 즉 메시지를 받았을 때, 어떤 메서드를 호출할 지 알려주는 어댑터 객체
    public MessageListenerAdapter listenerAdapter(StompRabbitController stompRabbitController) {
        return new MessageListenerAdapter(stompRabbitController, "receive");
    }


//    @Bean
//    public ConnectionFactory connectionFactory() {
//        CachingConnectionFactory factory = new CachingConnectionFactory();
//        factory.setHost("localhost");
//        factory.setUsername(rabbitMqUsername);
//        factory.setPassword(rabbitMqPassword);
//        return factory;
//    }

    @Bean // RabbitMQ 메시지에서 JSON을 직렬화하고 역직렬화하는 데 사용할 Jackson2JsonMessageConverter를 설정
    public Jackson2JsonMessageConverter jsonMessageConverter() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, true);
        objectMapper.registerModule(dateTimeModule());

        return new Jackson2JsonMessageConverter(objectMapper);
    }

    @Bean
    public JavaTimeModule dateTimeModule() {
        return new JavaTimeModule();
    }
}
