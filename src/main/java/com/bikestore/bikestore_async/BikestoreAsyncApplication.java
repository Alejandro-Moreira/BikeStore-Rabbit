package com.bikestore.bikestore_async;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Random;

@SpringBootApplication
public class BikestoreAsyncApplication {
    public static void main(String[] args) {
        SpringApplication.run(BikestoreAsyncApplication.class, args);
    }
}

// --- CONFIGURACIÓN DE CONVERSIÓN Y COLAS ---
@Configuration
class RabbitConfig {
    @Bean
    public Jackson2JsonMessageConverter jsonConverter() { return new Jackson2JsonMessageConverter(); }

    @Bean
    public Queue mainQueue() {
        return QueueBuilder.durable("orders.main")
                .withArgument("x-dead-letter-exchange", "orders.dlx")
                .withArgument("x-dead-letter-routing-key", "deadLetter")
                .build();
    }

    @Bean
    public Queue dlq() { return new Queue("orders.dlq"); }

    @Bean
    public DirectExchange dlx() { return new DirectExchange("orders.dlx"); }

    @Bean
    public Binding dlqBinding() {
        return BindingBuilder.bind(dlq()).to(dlx()).with("deadLetter");
    }
}

// --- MODELO DE DATOS ---
class OrderRequest implements Serializable {
    public String pedidoId;
    public String status;
    public String timestamp;
}

// --- PRODUCTOR (API REST) ---
@RestController
@RequestMapping("/orders")
class OrderProducer {
    @Autowired private RabbitTemplate rabbitTemplate;

    @PostMapping("/confirm")
    public String confirm(@RequestBody OrderRequest order) {
        order.timestamp = LocalDateTime.now().toString();
        rabbitTemplate.convertAndSend("orders.main", order);
        System.out.println("[PRODUCER] " + order.pedidoId + " | Event: Order sent to queue");
        return "Pedido " + order.pedidoId + " recibido correctamente.";
    }
}

// --- TRABAJADOR DE PAGOS (CON FALLO ALEATORIO) ---
@Component
class PaymentWorker {
    private final Random random = new Random();

    @RabbitListener(queues = "orders.main")
    public void processPayment(OrderRequest order) {
        String thread = Thread.currentThread().getName();
        System.out.println("[PAYMENT] " + order.pedidoId + " | Thread: " + thread + " | Event: Processing...");

        if (random.nextBoolean()) { // Simula fallo del 50%
            System.err.println("[PAYMENT] " + order.pedidoId + " | Event: PAYMENT FAILED");
            throw new RuntimeException("Gateway Timeout");
        }

        order.status = "PAID";
        System.out.println("[PAYMENT] " + order.pedidoId + " | Event: PAYMENT SUCCESSFUL");
    }
}

// --- TRABAJADOR DE EMAIL ---
@Component
class EmailWorker {
    @RabbitListener(queues = "orders.main")
    public void sendEmail(OrderRequest order) {
        if ("PAID".equals(order.status)) {
            System.out.println("[EMAIL] " + order.pedidoId + " | Event: Email sent to customer");
        }
    }
}