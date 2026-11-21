package com.yaswanth.creditscore.credit.config;

// Import necessary classes and annotations from Spring Framework and Kafka libraries.
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import com.yaswanth.creditscore.credit.dto.FinancialDataDTO;
import com.yaswanth.creditscore.credit.service.EmailService;
import java.util.HashMap;
import java.util.Map;

/**
 * KafkaConsumerConfig configures Kafka consumer related beans and services.
 * It uses @EnableKafka to enable support for @KafkaListener annotations in Spring.
 */
@EnableKafka
@Configuration
public class KafkaConsumerConfig {
    // Dependency injection for EmailService to send email notifications.
    @Autowired
    private EmailService emailService;  

    /**
     * Defines a bean to configure and create a ConsumerFactory for Kafka consumers.
     * Sets necessary configurations like bootstrap servers, group ID, and deserializers.
     * @return ConsumerFactory configured for String keys and FinancialDataDTO values.
     */
    @Bean
    public ConsumerFactory<String, FinancialDataDTO> consumerFactory(
            @Value("${spring.kafka.bootstrap-servers:localhost:9092}") String bootstrapServers) {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "group_id");  // Group ID for this consumer group.
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());  // Deserializer for Kafka message keys.
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class.getName());  // Deserializer for Kafka message values configured for FinancialDataDTO.
        return new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(),
                new JsonDeserializer<>(FinancialDataDTO.class));
    }

    /**
     * Bean that configures a KafkaListenerContainerFactory to manage listener containers.
     * This factory supports concurrent message consumption from Kafka topics.
     * @return a configured ConcurrentKafkaListenerContainerFactory for FinancialDataDTO messages.
     */
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, FinancialDataDTO> kafkaListenerContainerFactory(
            @Value("${spring.kafka.listener.auto-startup:false}") boolean listenerAutoStartup,
            ConsumerFactory<String, FinancialDataDTO> consumerFactory) {
        ConcurrentKafkaListenerContainerFactory<String, FinancialDataDTO> factory = new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.setAutoStartup(listenerAutoStartup);
        return factory;
    }

    /**
     * KafkaListener method configured to listen to 'credit-score-updates' topic.
     * Processes incoming messages by triggering email notifications using the EmailService.
     * @param message FinancialDataDTO object containing data from the consumed Kafka message.
     */
    @KafkaListener(topics = "credit-score-updates", groupId = "group_id")
    public void handleClaimStatusUpdate(FinancialDataDTO message) {
        // Sending an email about the credit score update.
        emailService.sendEmail(message.getEmailId(), "Credit Score Update",
            "Your Credit Score has been updated to: " + message.getCreditScore());
    }
}
