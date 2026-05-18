package com.inkwell.newsletter.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String POST_EXCHANGE = "post.exchange";
    public static final String NEWSLETTER_EXCHANGE = "newsletter.exchange";

    public static final String NEWSLETTER_POST_QUEUE = "newsletter.post.queue";
    public static final String NEWSLETTER_DISPATCH_QUEUE = "newsletter.dispatch.queue";

    @Bean
    public TopicExchange postExchange() {
        return new TopicExchange(POST_EXCHANGE);
    }

    @Bean
    public TopicExchange newsletterExchange() {
        return new TopicExchange(NEWSLETTER_EXCHANGE);
    }

    @Bean
    public Queue newsletterPostQueue() {
        return new Queue(NEWSLETTER_POST_QUEUE);
    }

    @Bean
    public Queue newsletterDispatchQueue() {
        return new Queue(NEWSLETTER_DISPATCH_QUEUE);
    }

    @Bean
    public Binding postBinding(Queue newsletterPostQueue, TopicExchange postExchange) {
        return BindingBuilder.bind(newsletterPostQueue).to(postExchange).with("post.published");
    }

    @Bean
    public Binding dispatchBinding(Queue newsletterDispatchQueue, TopicExchange newsletterExchange) {
        return BindingBuilder.bind(newsletterDispatchQueue).to(newsletterExchange).with("newsletter.dispatch");
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter();
        // Crucial for cross-service events where package names might differ
        converter.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        return converter;
    }
}
