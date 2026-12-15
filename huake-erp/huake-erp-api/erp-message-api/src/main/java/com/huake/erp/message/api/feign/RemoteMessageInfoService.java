package com.huake.erp.message.api.feign;

import com.huake.erp.common.core.constant.ServiceNameConstants;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.PopupMessage;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.response.BaseResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 消息内容表服务
 *
 * @author 杨海生
 * @since 2025-07-31
 */
@FeignClient(contextId = "remoteMessageInfoService", value = ServiceNameConstants.MESSAGE_SERVICE, path = ApiUrlConstant.MESSAGE)
public interface RemoteMessageInfoService {

    /**
     * 推送消息
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      消息推送参数
     * @return BaseResult
     */
    @PostMapping("pushMessage")
    BaseResult<Void> pushMessage(@RequestParam("messageKeyEnum") MessageKeyEnum messageKeyEnum,
                                 @RequestBody MessagePushParam pushParam);

    /**
     * 保存临时消息
     *
     * @param message  弹窗消息
     * @param tenantId 租户ID
     * @return BaseResult
     */
    @PostMapping("saveTemporary")
    BaseResult<Void> saveTemporary(@RequestBody PopupMessage message,
                                   @RequestParam("tenantId") Long tenantId);

    /**
     * 异步推送无模板消息
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      消息推送参数
     * @return BaseResult
     */
    @PostMapping("asyncPushNoTemplateMessage")
    BaseResult<Void> asyncPushNoTemplateMessage(@RequestParam("messageKeyEnum") MessageKeyEnum messageKeyEnum,
                                                @RequestBody MessagePushParam pushParam);

    /**
     * 同步推送消息
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      消息推送参数
     * @return BaseResult
     */
    @PostMapping("syncPushMessage")
    BaseResult<Void> syncPushMessage(@RequestParam("messageKeyEnum") MessageKeyEnum messageKeyEnum,
                                     @RequestBody MessagePushParam pushParam);

    /**
     * 异步推送消息
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      消息推送参数
     * @return BaseResult
     */
    @PostMapping("asyncPushMessage")
    BaseResult<Void> asyncPushMessage(@RequestParam("messageKeyEnum") MessageKeyEnum messageKeyEnum,
                                      @RequestBody MessagePushParam pushParam);

}