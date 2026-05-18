package com.inkwell.notification.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String POST_EXCHANGE = "post.exchange";
    public static final String COMMENT_EXCHANGE = "comment.exchange";
    
    public static final String NOTIFICATION_POST_QUEUE = "notification.post.queue";
    public static final String NOTIFICATION_COMMENT_QUEUE = "notification.comment.queue";

    @Bean
    public TopicExchange postExchange() {
        return new TopicExchange(POST_EXCHANGE);
    }

    @Bean
    public TopicExchange commentExchange() {
        return new TopicExchange(COMMENT_EXCHANGE);
    }

    @Bean
    public Queue notificationPostQueue() {
        return new Queue(NOTIFICATION_POST_QUEUE);
    }

    @Bean
    public Queue notificationCommentQueue() {
        return new Queue(NOTIFICATION_COMMENT_QUEUE);
    }

    @Bean
    public Binding postBinding(Queue notificationPostQueue, TopicExchange postExchange) {
        return BindingBuilder.bind(notificationPostQueue).to(postExchange).with("post.published");
    }

    @Bean
    public Binding commentBinding(Queue notificationCommentQueue, TopicExchange commentExchange) {
        return BindingBuilder.bind(notificationCommentQueue).to(commentExchange).with("comment.notification");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
