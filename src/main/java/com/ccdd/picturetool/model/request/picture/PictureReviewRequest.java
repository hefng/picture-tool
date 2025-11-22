package com.ccdd.picturetool.model.request.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * 图片审核请求
 * @author He_Fng
 */
@Data
public class PictureReviewRequest implements Serializable {
    /**
     * 图片id
     */
    private Long id;

    /**
     * 图片审核状态 0-未审核 1-审核通过 2-审核不通过
     */
    private Integer reviewStatus;

    /**
     * 审核不通过原因
     */
    private String reviewMessage;

    private static final long serialVersionUID = 1L;
}
