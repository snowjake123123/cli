package com.huake.erp.message.controller;

import com.huake.erp.message.service.MessageInfoService;
import com.huake.erp.message.service.MessageService;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.PopupMessage;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.DeferredResult;

import javax.annotation.Resource;
import java.util.ArrayList;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 消息内容表(MessageInfo)表控制层
 *
 * @author sunxk
 * @since 2023-03-29
 */
@RestController
@RequestMapping(ApiUrlConstant.MESSAGE)
@Api(tags = "消息推送内容")
public class MessageInfoController {

    @Resource
    private MessageService messageService;

    @Resource
    private MessageInfoService messageInfoService;

    /**
     * 消息轮询 长轮询
     *
     * @return DeferredResult
     */
    @PostMapping("polling")
    @ApiOperation(value = "消息轮询")
    public DeferredResult<BaseResult<List<PopupMessage>>> polling(HttpServletRequest request) {
        return messageService.polling(request);
    }

    @PostMapping("mobile/polling")
    @ApiOperation(value = "手机端消息轮询")
    public BaseResult<Boolean> mobilePolling(HttpServletRequest request) {
        return messageService.mobilePolling(request);
    }

    /**
     * 推送消息
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      消息推送参数
     * @return BaseResult
     */
    @PostMapping("pushMessage")
    @ApiOperation(value = "推送消息")
    public BaseResult<Void> pushMessage(@RequestParam("messageKeyEnum") MessageKeyEnum messageKeyEnum,
                                        @RequestBody MessagePushParam pushParam) {
        messageInfoService.pushMessage(messageKeyEnum, pushParam);
        return BaseResult.ofSuccess();
    }

    /**
     * 保存临时消息
     *
     * @param message  弹窗消息
     * @param tenantId 租户ID
     * @return BaseResult
     */
    @PostMapping("saveTemporary")
    @ApiOperation(value = "保存临时消息")
    public BaseResult<Void> saveTemporary(@RequestBody PopupMessage message,
                                          @RequestParam("tenantId") Long tenantId) {
        messageInfoService.saveTemporary(message, tenantId);
        return BaseResult.ofSuccess();
    }

    /**
     * 异步推送无模板消息
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      消息推送参数
     * @return BaseResult
     */
    @PostMapping("asyncPushNoTemplateMessage")
    @ApiOperation(value = "异步推送无模板消息")
    public BaseResult<Void> asyncPushNoTemplateMessage(@RequestParam("messageKeyEnum") MessageKeyEnum messageKeyEnum,
                                                       @RequestBody MessagePushParam pushParam) {
        // 直接调用 MessagePushUtil 的逻辑
        messageInfoService.saveTemporary(buildNoTemplateMessage(messageKeyEnum, pushParam), pushParam.getTenantId());
        return BaseResult.ofSuccess();
    }

    /**
     * 同步推送消息
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      消息推送参数
     * @return BaseResult
     */
    @PostMapping("syncPushMessage")
    @ApiOperation(value = "同步推送消息")
    public BaseResult<Void> syncPushMessage(@RequestParam("messageKeyEnum") MessageKeyEnum messageKeyEnum,
                                            @RequestBody MessagePushParam pushParam) {
        messageInfoService.pushMessage(messageKeyEnum, pushParam);
        return BaseResult.ofSuccess();
    }

    /**
     * 异步推送消息
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      消息推送参数
     * @return BaseResult
     */
    @PostMapping("asyncPushMessage")
    @ApiOperation(value = "异步推送消息")
    public BaseResult<Void> asyncPushMessage(@RequestParam("messageKeyEnum") MessageKeyEnum messageKeyEnum,
                                             @RequestBody MessagePushParam pushParam) {
        messageInfoService.pushMessage(messageKeyEnum, pushParam);
        return BaseResult.ofSuccess();
    }

    /**
     * 构建无模板消息
     */
    private PopupMessage buildNoTemplateMessage(MessageKeyEnum messageKeyEnum, MessagePushParam pushParam) {
        PopupMessage message = new PopupMessage();
        message.setOrgId(pushParam.getOrgId());
        message.setToIds(new ArrayList<>(pushParam.getToIds()));
        message.setMsgType(1); // MessageTypeEnum.SYS_NOTICE.getKey()
        message.setMsgKey(messageKeyEnum.getMsgKey());
        message.setMsgTitle(messageKeyEnum.getMsgTitle());
        MessageBodyParam bodyParam = pushParam.getBodyParam();
        if (bodyParam != null && bodyParam.getContentParams() != null) {
            message.setMsgContent(String.join(",",
                    java.util.Arrays.stream(bodyParam.getContentParams())
                            .map(String::valueOf)
                            .toArray(String[]::new)));
        }
        message.setIsJump(messageKeyEnum.getIsJump());
        message.setPushType(pushParam.getPushType());
        message.setMessageJumpList(pushParam.getMessageJumpParamVos());
        if (pushParam.getMailExtJson() != null && !pushParam.getMailExtJson().trim().isEmpty()) {
            message.setMailExtJson(pushParam.getMailExtJson());
        }
        return message;
    }

}

