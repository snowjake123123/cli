package com.huake.erp.message.utils;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.enums.MessageTypeEnum;
import com.huake.erp.message.service.MessageInfoService;
import com.huake.erp.message.service.MessageTemplateService;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.PopupMessage;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 消息推送工具类
 *
 * @author xiaokang
 * @since 2023-07-21
 */
@Slf4j
public final class MessagePushUtil {

    /**
     * 消息模板服务
     *
     * @return #{@link MessageTemplateService}
     */
    private static MessageTemplateService getMessageTemplateService() {
        return SpringUtil.getBean("messageTemplateService");
    }


    /**
     * 消息发送服务
     *
     * @return #{@link MessageInfoService}
     */
    private static MessageInfoService getMessageInfoService() {
        return SpringUtil.getBean("messageInfoService");
    }


    /**
     * 消息推送
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      消息内容
     */
    private static void doPush(MessageKeyEnum messageKeyEnum, MessagePushParam pushParam) {
        getMessageInfoService().pushMessage(messageKeyEnum, pushParam);
    }


    /**
     * 同步消息推送 确定可以获取到当前登录人租户ID、组织ID的情况下使用
     * 不传billType是因为 messageKeyEnum 可以确定是哪个业务单据
     *
     * @param messageKeyEnum msgKey
     * @param pushParam      消息参数
     */
    public static void syncPushMessage(MessageKeyEnum messageKeyEnum, MessagePushParam pushParam) {
        if (ObjectUtil.hasNull(messageKeyEnum, pushParam) || Objects.isNull(pushParam.getBodyParam())) {
            log.error("syncPushMessage param error pushParam = {}", pushParam);
            throw new ServiceException(AdminErrorCode.ABNORMAL_PARAMETERS_FOR_MESSAGE_PUSH);
        }
        if (!hasValidRecipient(pushParam)) {
            log.warn("syncPushMessage 无有效接收人，跳过消息推送! messageKey = {}", messageKeyEnum.getMsgKey());
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        pushParam.setTenantId(user.getTenantId());
        pushParam.setOrgId(user.getOrgId());
        doPush(messageKeyEnum, pushParam);
    }


    /**
     * 异步消息推送 使用场景 适用于定时任务拿不到当前登录人和当前租户的场景
     *
     * @param messageKeyEnum msgKey
     * @param pushParam      消息推送参数
     */
    public static void asyncPushMessage(MessageKeyEnum messageKeyEnum, MessagePushParam pushParam) {
        if (ObjectUtil.hasNull(messageKeyEnum, pushParam) || Objects.isNull(pushParam.getBodyParam())
                || Objects.isNull(pushParam.getTenantId()) || Objects.isNull(pushParam.getOrgId())) {
            log.error("asyncPushMessage param error! pushParam ={}", pushParam);
            throw new ServiceException(AdminErrorCode.ABNORMAL_PARAMETERS_FOR_MESSAGE_PUSH);
        }
        if (!hasValidRecipient(pushParam)) {
            log.warn("asyncPushMessage 无有效接收人，跳过消息推送! messageKey = {}", messageKeyEnum.getMsgKey());
            return;
        }
        doPush(messageKeyEnum, pushParam);
    }

    /**
     * 异步消息推送 使用场景 适用于定时任务拿不到当前登录人和当前租户的场景
     *
     * @param messageKeyEnum msgKey
     * @param pushParam      消息推送参数
     */
    public static void asyncPushNoTemplateMessage(MessageKeyEnum messageKeyEnum, MessagePushParam pushParam) {
        if (ObjectUtil.hasNull(messageKeyEnum, pushParam)
                || Objects.isNull(pushParam.getBodyParam())
                || Objects.isNull(pushParam.getTenantId())
                || Objects.isNull(pushParam.getOrgId())) {
            log.error("asyncPushNoTemplateMessage param error! pushParam ={}", pushParam);
            throw new ServiceException(AdminErrorCode.ABNORMAL_PARAMETERS_FOR_MESSAGE_PUSH);
        }
        if (!hasValidRecipient(pushParam)) {
            log.warn("asyncPushNoTemplateMessage 无有效接收人，跳过消息推送! messageKey = {}", messageKeyEnum.getMsgKey());
            return;
        }
        // 存redis
        getMessageInfoService().saveTemporary(buildNoTemplateMessage(messageKeyEnum, pushParam), pushParam.getTenantId());
    }

    /**
     * 校验并规整消息接收人
     * <p>
     * 背景：Hutool 的 CollUtil.newHashSet/newArrayList 不会剔除 null 元素，CollUtil.join 会把 null 渲染成字符串 "null"，
     * 消息落库后 Long.valueOf("null") 抛 NumberFormatException，并沿调用链打断逆向流程（撤回/关闭/作废）的主业务事务。
     * 这里统一过滤 null 接收人并写回参数；过滤后无有效接收人时按「无需推送」处理（消息是业务副作用，不应打断主流程）。
     *
     * @param pushParam 消息推送参数
     * @return true-存在有效接收人（已把过滤结果写回 pushParam）；false-无有效接收人
     */
    private static boolean hasValidRecipient(MessagePushParam pushParam) {
        if (CollUtil.isEmpty(pushParam.getToIds())) {
            return false;
        }
        List<Long> validIds = pushParam.getToIds().stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollUtil.isEmpty(validIds)) {
            return false;
        }
        pushParam.setToIds(validIds);
        return true;
    }

    /**
     * 消息推送
     *
     * @param messageKeyEnum msgKey
     * @param pushParam      消息内容参数
     * @return msg
     */
    private static PopupMessage buildNoTemplateMessage(MessageKeyEnum messageKeyEnum, MessagePushParam pushParam) {
        PopupMessage message = new PopupMessage();
        message.setOrgId(pushParam.getOrgId());
        message.setToIds(CollUtil.newArrayList(pushParam.getToIds()));
        message.setMsgType(MessageTypeEnum.SYS_NOTICE.getKey());
        message.setMsgKey(messageKeyEnum.getMsgKey());
        message.setMsgTitle(messageKeyEnum.getMsgTitle());
        MessageBodyParam bodyParam = pushParam.getBodyParam();
        message.setMsgContent(ArrayUtil.join(bodyParam.getContentParams(), StrPool.COMMA));
        message.setIsJump(messageKeyEnum.getIsJump());
        message.setPushType(pushParam.getPushType());
        message.setMessageJumpList(pushParam.getMessageJumpParamVos());
        if (CharSequenceUtil.isNotBlank(pushParam.getMailExtJson())) {
            message.setMailExtJson(pushParam.getMailExtJson());
        }
        return message;
    }

    public static void deleteMessageByBillIdsAndBillType(List<Long> objectIds, Integer objectType) {
        if (CollUtil.isEmpty(objectIds) || Objects.isNull(objectType)) {
            return;
        }
        getMessageInfoService().deleteMessageByBillIdsAndBillType(objectIds, objectType);
    }

    private MessagePushUtil() {
    }

}
