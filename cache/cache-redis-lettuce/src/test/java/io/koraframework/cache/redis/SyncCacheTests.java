package io.koraframework.cache.redis;

import io.koraframework.test.redis.RedisParams;
import io.koraframework.test.redis.RedisTestContainer;
import io.lettuce.core.FlushMode;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.List;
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
}
