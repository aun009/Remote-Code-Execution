package com.arun.rce.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE_NAME = "execution_queue";
    public static final String EXCHANGE_NAME = "execution_exchange";
    public static final String ROUTING_KEY = "execution_routing_key";

    @Bean
    public Queue queue() {
        return new Queue(QUEUE_NAME, true); // true means, even after the restart dont delete it
    }

    @Bean
    public DirectExchange exchange() {
        return new DirectExchange(EXCHANGE_NAME);
    }

    @Bean
    public Binding binding(Queue queue, DirectExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY); //  it connects everything , if routing key matches send msg to this queue
    }
}