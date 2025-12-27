package com.ccdd.picturetool.api.aliyun.model.request;

import cn.hutool.core.annotation.Alias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 图像外扩请求对象
 * @author He_Fng
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreatePictureOutPaintingRequest implements Serializable {

    private String model;

    private Input input;

    private Parameters parameters;

    private static final long serialVersionUID = 123L;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Input implements Serializable {
        @Alias("image_url")
        private String imageUrl;

        private static final long serialVersionUID = 132L;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Parameters implements Serializable{
        @JsonProperty("x_scale")
        @Alias("x_scale")
        private Double xScale;

        @JsonProperty("y_scale")
        @Alias("y_scale")
        private Double yScale;

        private static final long serialVersionUID = 144L;
    }
}