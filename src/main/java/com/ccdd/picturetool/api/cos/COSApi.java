package com.ccdd.picturetool.api.cos;

import com.ccdd.picturetool.config.COSClientConfig;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.ciModel.image.ImageLabelRequest;
import com.qcloud.cos.model.ciModel.image.ImageLabelResponse;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;

/**
 * cos相关接口
 *
 * @author He_Fng
 */
@Component
public class COSApi {

    @Resource
    private COSClient cosClient;

    @Resource
    private COSClientConfig cosClientConfig;

    /**
     * 图片标签检测
     *
     * @param objectKey
     * @return
     */
    public ImageLabelResponse detectImageLabels(String objectKey) {
        ImageLabelRequest request = new ImageLabelRequest();
        request.setBucketName(cosClientConfig.getBucket());
        request.setObjectKey(objectKey);
        return cosClient.getImageLabel(request);
    }

}
