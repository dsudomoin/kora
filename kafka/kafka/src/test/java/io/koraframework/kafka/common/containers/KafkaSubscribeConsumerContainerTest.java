package io.koraframework.kafka.common.containers;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import io.koraframework.kafka.common.consumer.$KafkaListenerConfig_ConfigValueMapper;
import io.koraframework.kafka.common.consumer.KafkaListenerConfig;
import io.koraframework.kafka.common.consumer.telemetry.impl.NoopKafkaConsumerTelemetry;
import org.apache.kafka.clients.CommonClientConfigs;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.IntegerDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.slf4j.LoggerFactory;
import io.koraframework.common.Either;
import io.koraframework.kafka.common.consumer.containers.KafkaSubscribeConsumerContainer;
import io.koraframework.kafka.common.consumer.telemetry.*;
import io.koraframework.kafka.common.exceptions.RecordValueDeserializationException;
import io.koraframework.test.kafka.KafkaParams;
import io.koraframework.test.kafka.KafkaTestContainer;

import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(KafkaTestContainer.class)
class KafkaSubscribeConsumerContainerTest {
    static {
        if (LoggerFactory.getLogger("org.apache.kafka") instanceof Logger log) {
            log.setLevel(Level.OFF);
        }
    }

    KafkaParams params;

    @Test
    void test() throws InterruptedException {
        var p = KafkaTestContainer.getParams();

        var testTopic = params.createTopic("test-topic", 3);
        var config = config(testTopic, null);
        var queue = new ArrayBlockingQueue<>(3);
        var container = new KafkaSubscribeConsumerContainer<>("test", "test", config, new StringDeserializer(), new IntegerDeserializer(), (observation, records, consumer, commitAllowed) -> {
            for (var record : records) {
                try {
                    var value = record.value();
                    queue.offer(value);
                } catch (Exception e) {
                    queue.offer(e);
                }
            }
            consumer.commitSync();
        }, new NoopKafkaConsumerTelemetry(), null);
        try {
            container.init();
            params.send("test-topic", 0, "1", 1);
            assertThat(queue.poll(20, TimeUnit.SECONDS)).isEqualTo(1);
            params.send("test-topic", 1, "2", 2);
            assertThat(queue.poll(10, TimeUnit.SECONDS)).isEqualTo(2);
            params.send("test-topic", 2, "err", "err");
            assertThat(queue.poll(10, TimeUnit.SECONDS)).isInstanceOf(RecordValueDeserializationException.class);
        } finally {
            container.release();
        }
    }

    @Test
    void failedObservePollDoesNotReportThePreviousObservation() {
        var first = Mockito.mock(KafkaConsumerPollObservation.class);
        var telemetry = Mockito.mock(KafkaConsumerTelemetry.class);
        Mockito.when(telemetry.observePoll())
            .thenReturn(first)
            .thenThrow(new IllegalStateException("observePoll failed"))
            .thenReturn(Mockito.mock(KafkaConsumerPollObservation.class));
        var container = new KafkaSubscribeConsumerContainer<>("test", "test", config(params.createTopic("test-topic", 1), Duration.ofSeconds(10)), new StringDeserializer(), new StringDeserializer(), (observation, records, consumer, commitAllowed) -> {}, telemetry, null);
        try {
            container.init();
            Mockito.verify(telemetry, Mockito.timeout(10000).atLeast(3)).observePoll();

            Mockito.verify(first, Mockito.never()).observeError(Mockito.any());
            Mockito.verify(first, Mockito.never()).end();
        } finally {
            container.release();
        }
    }

    @Test
    void initKeepsTheInterruptOfTheCallingThread() {
        var container = new KafkaSubscribeConsumerContainer<>("test", "test", config(params.createTopic("test-topic", 1), Duration.ofSeconds(10)), new StringDeserializer(), new StringDeserializer(), (observation, records, consumer, commitAllowed) -> {}, new NoopKafkaConsumerTelemetry(), null);
        try {
            Thread.currentThread().interrupt();
            container.init();

            assertThat(Thread.interrupted()).isTrue();
        } finally {
            container.release();
        }
    }

    @Test
    void releaseKeepsTheInterruptOfTheCallingThread() throws InterruptedException {
        var handling = new CountDownLatch(1);
        var container = new KafkaSubscribeConsumerContainer<>("test", "test", config(params.createTopic("test-topic", 1), Duration.ofSeconds(10)), new StringDeserializer(), new StringDeserializer(), (observation, records, consumer, commitAllowed) -> {
            handling.countDown();
            LockSupport.parkNanos(Duration.ofSeconds(5).toNanos());
        }, new NoopKafkaConsumerTelemetry(), null);
        container.init();
        assertThat(handling.await(10, TimeUnit.SECONDS)).isTrue();

        Thread.currentThread().interrupt();
        container.release();

        assertThat(Thread.interrupted()).isTrue();
    }

    private KafkaListenerConfig config(String topic, @Nullable Duration initializationFailTimeout) {
        var driverProps = new Properties();
        driverProps.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, params.bootstrapServers());
        driverProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        driverProps.put(CommonClientConfigs.GROUP_ID_CONFIG, UUID.randomUUID().toString());
        return new $KafkaListenerConfig_ConfigValueMapper.KafkaListenerConfig_Impl(
            driverProps,
            List.of(topic),
            null,
            null,
            Either.right(KafkaListenerConfig.Offset.earliest),
            Duration.ofMillis(100),
            Duration.ofMillis(100),
            Integer.valueOf(1),
            Duration.ofSeconds(10),
            Duration.ofSeconds(10),
            true,
            initializationFailTimeout,
            new $KafkaConsumerTelemetryConfig_ConfigValueMapper.KafkaConsumerTelemetryConfig_Impl(
                new $KafkaConsumerTelemetryConfig_KafkaConsumerLoggingConfig_ConfigValueMapper.KafkaConsumerLoggingConfig_Defaults(),
                new $KafkaConsumerTelemetryConfig_KafkaConsumerMetricsConfig_ConfigValueMapper.KafkaConsumerMetricsConfig_Defaults(),
                new $KafkaConsumerTelemetryConfig_KafkaConsumerTracingConfig_ConfigValueMapper.KafkaConsumerTracingConfig_Defaults()
            )
        );
    }
}
