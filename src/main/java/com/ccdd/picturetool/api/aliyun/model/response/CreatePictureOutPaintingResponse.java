package com.ccdd.picturetool.api.aliyun.model.response;

import lombok.Data;

import java.io.Serializable;

/**
 * 创建扩图任务响应对象
 *
 * @author He_Fng
 */
@Data
public class CreatePictureOutPaintingResponse implements Serializable {

    private Output output;
    private String requestId;

    private static final long serialVersionUID = 1L;

    @Data
    public static class Output implements Serializable {
        /**
         * 任务状态：PENDING (排队中), RUNNING (处理中), SUCCEEDED (成功), FAILED (失败)
         */
        private String taskStatus;

        /**
         * 任务唯一标识 ID
         */
        private String taskId;

        private static final long serialVersionUID = 1L;
    }
}