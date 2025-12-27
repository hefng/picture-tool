package com.ccdd.picturetool.api.aliyun.model.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 获取扩图任务响应
 *
 * @author He_Fng
 */
@Data
public class GetPictureOutPaintingTaskResponse implements Serializable {

    @JsonProperty("request_id")
    private String requestId;

    private Output output;

    private Usage usage;

    private static final long serialVersionUID = 1L;

    @Data
    public static class Output implements Serializable {
        @JsonProperty("task_id")
        private String taskId;

        @JsonProperty("task_status")
        private String taskStatus;

        @JsonProperty("submit_time")
        private String submitTime;

        @JsonProperty("scheduled_time")
        private String scheduledTime;

        @JsonProperty("end_time")
        private String endTime;

        @JsonProperty("output_image_url")
        private String outputImageUrl;

        private static final long serialVersionUID = 1L;
    }

    @Data
    public static class Usage implements Serializable{
        @JsonProperty("image_count")
        private Integer imageCount;

        private static final long serialVersionUID = 1L;
    }
}