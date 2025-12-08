package com.ccdd.picturetool.manager;

import cn.hutool.core.io.FileUtil;
import com.ccdd.picturetool.config.COSClientConfig;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.exception.CosServiceException;
import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.GetObjectRequest;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.PicOperations;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Component
public class COSManager {

    @Resource
    private COSClientConfig cosClientConfig;

    @Resource
    private COSClient cosClient;

    /**
     * 上传图片并获取图片信息
     *
     * @param key
     * @param file
     * @return
     */
    public PutObjectResult putPictureObject(String key, File file) {
        try {
            PutObjectRequest putObjectRequest = new PutObjectRequest(cosClientConfig.getBucket(), key, file);
            // 设置图片处理操作，获取图片信息
            PicOperations picOperations = new PicOperations();
            picOperations.setIsPicInfo(1);
            List<PicOperations.Rule> rules = new ArrayList<>();
            // 设置图片转换规则，转换为webp格式
            PicOperations.Rule rule = new PicOperations.Rule();
            rule.setBucket(cosClientConfig.getBucket());
            rule.setRule("imageMogr2/format/webp");
            String ruleKey = FileUtil.mainName(key) + ".webp";
            rule.setFileId(ruleKey);
            rules.add(rule);
            // 设置图片缩放规则
            PicOperations.Rule thumbnailRule = new PicOperations.Rule();
            thumbnailRule.setBucket(cosClientConfig.getBucket());
            // /thumbnail/!<Scale>p 指定图片的宽高为原图的 Scale%，取值范围为1 - 1000的整数，超出则不处理。
            thumbnailRule.setRule("imageMogr2/thumbnail/!50p");
            String thumbnailKey = FileUtil.mainName(key) + "_thumbnail";
            thumbnailRule.setFileId(thumbnailKey);
            rules.add(thumbnailRule);
            picOperations.setRules(rules);
            putObjectRequest.setPicOperations(picOperations);
            return cosClient.putObject(putObjectRequest);
        } catch (CosServiceException serverException) {
            // 处理服务端异常
            serverException.printStackTrace();
        } catch (CosClientException clientException) {
            // 处理客户端异常
            clientException.printStackTrace();
        }
        return null;
    }

    /**
     * 下载对象存储中的文件
     *
     * @param key
     * @return
     */
    public COSObject getObject(String key) {
        try {
            GetObjectRequest getObjectRequest = new GetObjectRequest(cosClientConfig.getBucket(), key);
            return cosClient.getObject(getObjectRequest);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取COS对象失败：" + e.getMessage());
        }
    }

    /**
     * 删除对象存储中的文件
     *
     * @param key
     */
    public void deleteObject(String key) {
        try {
            cosClient.deleteObject(cosClientConfig.getBucket(), key);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "删除COS对象失败：" + e.getMessage());
        }
    }
}
