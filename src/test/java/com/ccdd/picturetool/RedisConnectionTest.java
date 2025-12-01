package com.ccdd.picturetool;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.annotation.Resource;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class RedisConnectionTest {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Test
    void testRedisPingAndSetGet() {
        assertNotNull(stringRedisTemplate, "StringRedisTemplate 未注入");

        // 执行 PING（处理返回可能为 byte[] 或 String 的情况）
        String ping = stringRedisTemplate.execute((RedisCallback<String>) connection -> {
            Object raw = connection.ping();
            if (raw == null) return null;
            if (raw instanceof byte[]) return new String((byte[]) raw);
            return raw.toString();
        });
        assertNotNull(ping, "Redis PING 返回为空");
        assertTrue("PONG".equalsIgnoreCase(ping), "Redis PING 返回异常: " + ping);

        // 简单的 set/get 验证
        String key = "test:redis:connection";
        stringRedisTemplate.opsForValue().set(key, "ok");
        String val = stringRedisTemplate.opsForValue().get(key);
        assertEquals("ok", val, "Redis set/get 验证失败");
        stringRedisTemplate.delete(key);
    }
}
