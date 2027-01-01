package io.koraframework.cache.redis;

import io.koraframework.test.redis.RedisParams;
import io.koraframework.test.redis.RedisTestContainer;
import io.koraframework.cache.redis.telemetry.RedisCacheObservation;
import io.lettuce.core.FlushMode;
import io.lettuce.core.RedisCommandExecutionException;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.opentelemetry.api.trace.Span;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.mockito.Mockito;

import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.Map;
import java.util.Set;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@RedisTestContainer
class SyncCacheTests extends AbstractSyncCacheTests {

    @BeforeEach
    void setup(RedisParams redisParams) throws Exception {
        this.redisParams = redisParams;
        redisParams.execute(cmd -> cmd.flushall(FlushMode.SYNC));
        if (cache == null) {
            cache = createCache(redisParams);
        }
    }

    @Test
    void operationsAreDisabledWhenConfigDisabled() throws Exception {
        // given
        var disabledCache = createCacheDisabled(redisParams);

        // when
        assertEquals("1", disabledCache.put("1", "1"));
        assertEquals(Map.of("2", "2"), disabledCache.put(Map.of("2", "2")));

        // then
        assertNull(disabledCache.get("1"));
        assertTrue(disabledCache.get(List.of("1", "2")).isEmpty());

        // when
        assertEquals("3", disabledCache.computeIfAbsent("3", k -> "3"));
        assertEquals(Map.of("4", "4"), disabledCache.computeIfAbsent(Set.of("4"), keys -> Map.of("4", "4")));

        // then
        assertNull(disabledCache.get("3"));
        assertTrue(disabledCache.get(List.of("4")).isEmpty());
    }

    @Test
    void failedComputeIfAbsentReportsTheCauseAsErrorType() throws Exception {
        var meterRegistry = new SimpleMeterRegistry();
        var meteredCache = createCache(redisParams, meterRegistry);
        redisParams.execute(cmd -> cmd.lpush(PREFIX + ":1", "not a string value"));

        assertEquals("1", meteredCache.computeIfAbsent("1", key -> "1"));

        var errorTypes = meterRegistry.get("cache.operation.duration").timers().stream()
            .map(timer -> timer.getId().getTag("error.type"))
            .toList();
        assertEquals(List.of("io.lettuce.core.RedisCommandExecutionException"), errorTypes);
    }

    @Test
    void failedComputeIfAbsentObservesTheCause() throws Exception {
        var observation = Mockito.mock(RedisCacheObservation.class);
        Mockito.when(observation.span()).thenReturn(Span.getInvalid());
        var observedCache = createCache(redisParams, (configPath, cacheImpl, config) -> operation -> observation);

        redisParams.execute(cmd -> cmd.lpush(PREFIX + ":1", "not a string value"));
        assertEquals("1", observedCache.computeIfAbsent("1", key -> "1"));

        Mockito.verify(observation).observeError(Mockito.any(RedisCommandExecutionException.class));
        Mockito.verify(observation, Mockito.never()).observeError(Mockito.any(CompletionException.class));
    }
}
