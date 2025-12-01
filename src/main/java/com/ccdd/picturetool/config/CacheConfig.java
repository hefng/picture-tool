// java
package com.ccdd.picturetool.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Caffeine缓存配置类
 * @author He_Fng
 * @since 2025/11/30
 */
@Configuration
public class CacheConfig {
    /**
     * Caffeine缓存实例
     * @return
     */
    @Bean
    public Cache<String, String> caffeineInstance() {
        return Caffeine.newBuilder()
                .maximumSize(10_000L)
                .expireAfterWrite(Duration.ofMinutes(5))
                .build();
    }
}
