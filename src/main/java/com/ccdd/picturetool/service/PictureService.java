package com.ccdd.picturetool.service;

import com.ccdd.picturetool.model.entity.Picture;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.response.PictureResponse;
import com.ccdd.picturetool.model.response.PictureUploadResponse;
import org.springframework.web.multipart.MultipartFile;

/**
 * @author 20906
 * @description 针对表【picture(图片表)】的数据库操作Service
 * @createDate 2025-11-15 20:44:47
 */
public interface PictureService extends IService<Picture> {

    /**
     * 图片上传
     *
     * @param pictureId 图片id
     * @param multipartFile 图片文件
     * @param loginUser 当前登录用户
     * @return
     */
    PictureResponse pictureUpload(Long pictureId, MultipartFile multipartFile, User loginUser);

    /**
     * 删除旧图片
     *
     * @param pictureUrl 旧图片url
     */
    void deleteOldPicture(String pictureUrl);
}
