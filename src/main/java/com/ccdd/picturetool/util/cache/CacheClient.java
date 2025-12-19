package com.ccdd.picturetool.util.cache;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.ccdd.picturetool.config.CacheConfig;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.manager.BloomFilterManager;
import com.github.benmanes.caffeine.cache.Cache;
import com.qcloud.cos.utils.Md5Utils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Redis缓存工具类
 *
 * @author He_Fng
 * @date 2025/11/20 15:30
 */
@Slf4j
@Component
public class CacheClient {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private CacheConfig cacheConfig;

    @Resource
    private BloomFilterManager bloomFilterManager;

    /**
     * 查询缓存，如果不存在则保存null值防止缓存穿透
     *
     * @param CPrefix
     * @param key
     * @param rClass
     * @param expireTime
     * @param timeUnit
     * @param <R>
     * @param <K>
     * @return
     */
    public <R, K> R queryWhitSaveNull(String CPrefix,
                                      String RPrefix,
                                      K key,
                                      Class<R> rClass,
                                      Function<K, R> dbFunction,
                                      Integer expireTime,
                                      TimeUnit timeUnit) {
        // 查询本地缓存
        Cache<String, String> cache = cacheConfig.caffeineInstance();
        String queryCondition = JSONUtil.toJsonStr(key);
        String hashKey = Md5Utils.md5Hex(queryCondition.getBytes());
        String caffeineKey = CPrefix + ":" + hashKey;
        String json = cache.getIfPresent(caffeineKey);
        R res;
        if (StrUtil.isNotBlank(json)) {
            // 有缓存，直接返回缓存数据
            log.info("从本地缓存中获取{}数据", caffeineKey);
            res = JSONUtil.toBean(json, rClass);
            return res;
        }
        // 本地无缓存，查询 Redis 是否有缓存
        ValueOperations<String, String> opsForValue = stringRedisTemplate.opsForValue();
        String redisKey = RPrefix + ":" + hashKey;
        json = opsForValue.get(redisKey);
        if (StrUtil.isNotBlank(json)) {
            // 有缓存，直接返回缓存数据，并设置到本地缓存
            log.info("从Redis缓存中获取图片分页数据");
            cache.put(caffeineKey, json);
            res = JSONUtil.toBean(json, rClass);
            return res;
        }
        // 本地和Redis均无缓存，查询数据库
        res = dbFunction.apply(key);
        // 直接将结果存入缓存，包括null值，防止缓存穿透
        String resJson = JSONUtil.toJsonStr(res);
        log.info("将数据存入缓存，caffeineKey：{}，redisKey：{}", caffeineKey, redisKey);
        cache.put(caffeineKey, resJson);
        opsForValue.set(redisKey, resJson, expireTime, timeUnit);
        return res;
    }

    /**
     * 查询缓存，使用布隆过滤器防止缓存穿透
     *
     * @param CPrefix
     * @param key
     * @param rClass
     * @param expireTime
     * @param timeUnit
     * @param <R>
     * @param <K>
     * @return
     */
    public <R, K> R queryWhitBloomFilter(String CPrefix,
                                      String RPrefix,
                                      K key,
                                      Class<R> rClass,
                                      Function<K, R> dbFunction,
                                      Integer expireTime,
                                      TimeUnit timeUnit) {
        // 查询布隆过滤器中是否存在数据
        ThrowUtil.throwIf(bloomFilterManager.notContains(String.valueOf(key)), ErrorCode.NOT_FOUND);
        // 查询本地缓存
        Cache<String, String> cache = cacheConfig.caffeineInstance();
        String queryCondition = String.valueOf(key);
        String hashKey = Md5Utils.md5Hex(queryCondition.getBytes());
        String caffeineKey = CPrefix + ":" + hashKey;
        String json = cache.getIfPresent(caffeineKey);
        R res;
        if (StrUtil.isNotBlank(json)) {
            // 有缓存，直接返回缓存数据
            log.info("从本地缓存中获取{}数据", caffeineKey);
            res = JSONUtil.toBean(json, rClass);
            return res;
        }
        // 本地无缓存，查询 Redis 是否有缓存
        ValueOperations<String, String> opsForValue = stringRedisTemplate.opsForValue();
        String redisKey = RPrefix + ":" + hashKey;
        json = opsForValue.get(redisKey);
        if (StrUtil.isNotBlank(json)) {
            // 有缓存，直接返回缓存数据，并设置到本地缓存
            log.info("从Redis缓存中获取图片分页数据");
            cache.put(caffeineKey, json);
            res = JSONUtil.toBean(json, rClass);
            return res;
        }
        // 本地和Redis均无缓存，查询数据库
        res = dbFunction.apply(key);
        // 直接将结果存入缓存，包括null值，防止缓存穿透
        String resJson = JSONUtil.toJsonStr(res);
        log.info("将数据存入缓存，caffeineKey：{}，redisKey：{}", caffeineKey, redisKey);
        cache.put(caffeineKey, resJson);
        opsForValue.set(redisKey, resJson, expireTime, timeUnit);
        return res;
    }
}
