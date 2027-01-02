package com.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Topics owned by this service. Spring creates them, or adds missing partitions, at startup. */
@Configuration
public class KafkaTopicConfig {

	public static final String BILLING_TOPIC = "billing-topic";

	@Bean
	public NewTopic billingTopic() {
		// One replica, because the local setup has a single broker.
		return TopicBuilder.name(BILLING_TOPIC).partitions(3).replicas(1).build();
	}

}
