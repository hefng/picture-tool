package com.ccdd.picturetool.constant;

/**
 * Redis键常量
 * @author He_Fng
 * @since 2025/11/30
 */
public interface RedisKeyConstant {

    String PICTURE_TOOL = "picturetool:";

    /**
     * 图片分页缓存键
     */
    String PICTURE_PAGE_CACHE_KEY = PICTURE_TOOL + "picture:page:";

    /**
     * 单个图片查询缓存键
     */
    String PICTURE_QUERY_CACHE_KEY = PICTURE_TOOL + "picture:query:";

}
