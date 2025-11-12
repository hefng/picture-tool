package com.ccdd.picturetool.common;

import lombok.Data;
import org.springframework.boot.web.server.PortInUseException;

@Data
public class PageRequest {

    /**
     * 页大小
     */
    private int pageSize = 10;

    /**
     * 当前页号
     */
    private int pageNum = 1;

    /**
     * 排序字段
     */
    private String sortFiled;

    /**
     * 排序顺序（升序/降序）
     */
    private String sorted;

}
