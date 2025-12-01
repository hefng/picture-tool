package com.ccdd.picturetool.mapper;

import com.ccdd.picturetool.model.entity.Picture;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author 20906
 * @description 针对表【picture(图片表)】的数据库操作Mapper
 * @createDate 2025-11-15 20:44:47
 * @Entity com.ccdd.picturetool.model.entity.Picture
 */
public interface PictureMapper extends BaseMapper<Picture> {
    // 仅查询 id，按 id 递增与 limit 实现 keyset 扫描
    List<Long> selectIdsAfter(@Param("lastId") Long lastId, @Param("limit") int limit);
}




