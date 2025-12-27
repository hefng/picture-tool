package com.ccdd.picturetool.api.aliyun;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.ccdd.picturetool.api.aliyun.model.request.CreatePictureOutPaintingRequest;
import com.ccdd.picturetool.api.aliyun.model.response.CreatePictureOutPaintingResponse;
import com.ccdd.picturetool.api.aliyun.model.response.GetPictureOutPaintingTaskResponse;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 阿里云AI接口
 *
 * @author He_Fng
 */
@Component
@Slf4j
public class AliYunAiApi {

    @Value("${AliYun.apiKey}")
    private String apiKey;

    private static final String CREATE_PICTURE_OUT_PAINTING_URL = "https://dashscope.aliyuncs.com/api/v1/services/aigc/image2image/out-painting";

    private static final String GET_PICTURE_OUT_PAINTING_RESULT_URL = "https://dashscope.aliyuncs.com/api/v1/tasks/%s";

    /**
     * 创建扩图任务
     *
     * @param createPictureOutPaintingRequest 扩图请求参数
     * @return 扩图任务响应
     */
    public CreatePictureOutPaintingResponse createPictureOutPainting(CreatePictureOutPaintingRequest createPictureOutPaintingRequest) {
        // 校验参数
        if (createPictureOutPaintingRequest == null) {
            log.error("扩图参数不能为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "扩图参数不能为空");
        }
        // 发送请求
        try (HttpResponse httpResponse = HttpRequest.post(CREATE_PICTURE_OUT_PAINTING_URL)
                .header("X-DashScope-Async", "enable")
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(JSONUtil.toJsonStr(createPictureOutPaintingRequest))
                .execute()) {
            if (!httpResponse.isOk()) {
                log.error("创建扩图任务请求失败，状态码：{}，响应信息：{}", httpResponse.getStatus(), httpResponse.body());
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "创建扩图任务请求失败");
            }
            String body = httpResponse.body();
            log.info("创建扩图任务请求成功，响应信息：{}", body);
            return JSONUtil.toBean(body, CreatePictureOutPaintingResponse.class);
        }
    }

    /**
     * 获取扩图任务结果
     *
     * @param taskId 任务ID
     * @return 扩图任务结果响应
     */
    public GetPictureOutPaintingTaskResponse getPictureOutPaintingTask(String taskId) {
        // 校验参数
        if (taskId == null || taskId.isEmpty()) {
            log.error("任务ID不能为空");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "任务ID不能为空");
        }
        String url = String.format(GET_PICTURE_OUT_PAINTING_RESULT_URL, taskId);
        // 发送请求
        try (HttpResponse httpResponse = HttpRequest.get(url)
                .header("Authorization", "Bearer " + apiKey)
                .execute()) {
            if (!httpResponse.isOk()) {
                log.error("获取扩图任务请求失败，状态码：{}，响应信息：{}", httpResponse.getStatus(), httpResponse.body());
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取扩图任务请求失败");
            }
            String body = httpResponse.body();
            log.info("获取扩图任务请求成功，响应信息：{}", body);
            return JSONUtil.toBean(body, GetPictureOutPaintingTaskResponse.class);
        }
    }

}
