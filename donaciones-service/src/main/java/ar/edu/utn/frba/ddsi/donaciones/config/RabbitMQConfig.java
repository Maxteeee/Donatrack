package ar.edu.utn.frba.ddsi.donaciones.config;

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

    // La cola de Incentivos se declara también acá (igual que en Incentivos) para que los avisos
    // queden guardados en RabbitMQ aunque Incentivos no haya arrancado nunca.
    @Value("${app.rabbitmq.incentivos.exchange}")
    private String incentivosExchange;

    @Value("${app.rabbitmq.incentivos.queue}")
    private String incentivosQueue;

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
