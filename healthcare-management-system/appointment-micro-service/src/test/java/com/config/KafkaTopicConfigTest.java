package com.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;

class KafkaTopicConfigTest {

	@Test
	void declaresBillingTopicWithThreePartitions() {
		NewTopic topic = new KafkaTopicConfig().billingTopic();

		assertEquals("billing-topic", topic.name());
		assertEquals(3, topic.numPartitions());
		assertEquals(1, topic.replicationFactor());
	}

}
