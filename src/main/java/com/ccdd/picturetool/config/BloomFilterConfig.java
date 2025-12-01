package com.ccdd.picturetool.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 布隆过滤器配置类
 * @author He_Fng
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "bloom.filter")
public class BloomFilterConfig {
    /**
     * 名称
     */
    private String name;

    /**
     * 布隆过滤器容量
     */
    private Long capacity = 1024L;

    /**
     * 误判率
     */
    private Double falseProbability = 0.05D;
}
