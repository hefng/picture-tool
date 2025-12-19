package com.ccdd.picturetool.manager;

import com.ccdd.picturetool.config.BloomFilterConfig;
import com.ccdd.picturetool.mapper.PictureMapper;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBloomFilter;
import org.redisson.api.RedissonClient;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import java.util.List;
import java.util.function.Consumer;

/**
 * 布隆过滤器管理器
 * @author He_Fng
 * @since 2025/12/01
 */
@Service
@Slf4j
public class BloomFilterManager {

    @Resource
    private BloomFilterConfig bloomFilterConfig;

    @Resource
    private PictureMapper pictureMapper;

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private PlatformTransactionManager transactionManager;


    private RBloomFilter<String> rBloomFilter;

    private static final String BLOOM_FILTER_NAME = "bloomFilter";

    public synchronized void initBloomFilter() {
        if (rBloomFilter == null) {
            rBloomFilter = redissonClient.getBloomFilter(BLOOM_FILTER_NAME);
            // 检查布隆过滤器是否已经初始化
            if (!rBloomFilter.isExists()) {
                rBloomFilter.tryInit(bloomFilterConfig.getCapacity(), bloomFilterConfig.getFalseProbability());
            } else {
                log.info("Bloom filter already initialized");
            }
        }
    }

    /**
     * 添加元素到布隆过滤器
     * @param key
     */
    public void add(String key) {
        if (key == null) {
            log.warn("Attempt to add null key to Bloom filter");
            return;
        }

        rBloomFilter.add(key);
        log.debug("Added key: {} to Bloom filter", key);
    }

    /**
     * 检查元素是否存在于布隆过滤器
     * @param key
     * @return
     */
    public boolean contains(String key) {
        if (key == null) {
            log.warn("Attempt to check null key in Bloom filter");
            return false;
        }

        boolean result = rBloomFilter.contains(key);
        log.debug("Checked key: {} in Bloom filter, result: {}", key, result);
        return result;
    }

    /**
     * 检查元素是否不存在于布隆过滤器
     * @param key
     * @return
     */
    public boolean notContains(String key) {
        return !contains(key);
    }

    /**
     * 重新初始化布隆过滤器（仅在需要清空时调用）
     */
    public synchronized void reinitialize() {
        rBloomFilter.delete();
        rBloomFilter.tryInit(bloomFilterConfig.getCapacity(), bloomFilterConfig.getFalseProbability());
        log.info("Bloom filter reinitialized");
    }

    /**
     * 获取布隆过滤器的错误概率
     */
    public double getFalseProbability() {
        return bloomFilterConfig.getFalseProbability();
    }

    /**
     * 获取布隆过滤器的容量
     */
    public long getCapacity() {
        return bloomFilterConfig.getCapacity();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void initializeBloomFilter() throws Exception {
        // 在应用启动时初始化布隆过滤器
        initBloomFilter();

        TransactionTemplate txTemplate = new TransactionTemplate(transactionManager);
        txTemplate.setReadOnly(true);
        txTemplate.execute(status -> {
            scanAllPictureIds(1000, pictureId -> {
                String key = String.valueOf(pictureId);
                add(key);
            });
            return null;
        });
    }

    public void scanAllPictureIds(int batchSize, Consumer<Long> consumer) {
        long lastId = 0L;
        while (true) {
            List<Long> ids = pictureMapper.selectIdsAfter(lastId, batchSize);
            if (ids == null || ids.isEmpty()) {
                break;
            }
            ids.forEach(consumer);
            lastId = ids.get(ids.size() - 1);
        }
    }
}
