package com.ccdd.picturetool.manager.auth;

import java.util.HashMap;
import java.util.Map;

/**
 * 线程变量工具类
 * @author He_Fng
 */
public class ThreadLocalUtil {
    public static final ThreadLocal<Map<String, Object>> TRACE_ID = ThreadLocal.withInitial(HashMap::new);

    public static void clear() {
        TRACE_ID.remove();
    }

    public static void set(String key, Object value) {
        TRACE_ID.get().put(key, value);
    }

    public static Object get(String key) {
        return TRACE_ID.get().get(key);
    }
}
