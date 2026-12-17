package ar.edu.utn.frba.ddsi.incentivos.config;

import ar.edu.utn.frba.ddsi.common.outbox.OutboxConfiguration;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Import(OutboxConfiguration.class)
@Configuration
public class RabbitMQConfig {

    // Avisos de donaciones registradas y entregadas que publica Donaciones.
    @Value("${app.rabbitmq.incentivos.exchange}")
    private String incentivosExchange;

    @Value("${app.rabbitmq.incentivos.queue}")
    private String incentivosQueue;

    @Value("${app.rabbitmq.incentivos.failed-queue}")
    private String incentivosFailedQueue;

    @Value("${app.rabbitmq.incentivos.routing-key}")
    private String incentivosRoutingKey;

    @Bean
    public TopicExchange incentivosExchange() {
        return new TopicExchange(incentivosExchange, true, false);
    }

    @Bean
    public Queue incentivosDonacionesQueue() {
        return QueueBuilder.durable(incentivosQueue).build();
    }

    @Bean
    public Queue incentivosDonacionesFailedQueue() {
        return QueueBuilder.durable(incentivosFailedQueue).build();
    }

    @Bean
    public Binding incentivosDonacionesBinding(
            @Qualifier("incentivosDonacionesQueue") Queue queue,
            @Qualifier("incentivosExchange") TopicExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with(incentivosRoutingKey);
    }

    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        template.setMandatory(true);
        return template;
    }
}
