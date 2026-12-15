package com.huake.erp.mail.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSONObject;
import com.beust.jcommander.internal.Lists;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.entity.MailReceiveClue;
import com.huake.erp.mail.entity.MailReceiveDispense;
import com.huake.erp.mail.event.MailNewMessageNotificationEvent;
import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.vo.account.MailAccountVo;
import com.huake.erp.message.api.feign.RemoteMessageInfoService;
import com.huake.erp.message.enums.MessagePushEnum;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮件消息推送服务
 *
 * @author 杨海生
 * @since 2025-07-31
 */
@Slf4j
@Service
public class MailPushMsgService {

    @Resource
    private RemoteMessageInfoService remoteMessageInfoService;

    /**
     * 事务提交后推送新邮件消息
     *
     * @param event 新邮件通知事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleNewMailNotification(MailNewMessageNotificationEvent event) {
        if (event == null || event.getUser() == null || CollUtil.isEmpty(event.getMailInfos())) {
            return;
        }
        Map<Integer, List<MailInfo>> boxMap = event.getMailInfos().stream()
                .collect(Collectors.groupingBy(MailInfo::getFolderType));
        pushNewMailBoxMessage(event.getUser(), boxMap, MailFolderBoxEnum.INBOX.getKey());
        pushNewMailBoxMessage(event.getUser(), boxMap, MailFolderBoxEnum.JUNK.getKey());
    }

    /**
     * 推送指定邮箱类型的新邮件消息
     *
     * @param user   用户信息
     * @param boxMap 邮件箱分组
     * @param mailBox 邮件箱类型
     */
    private void pushNewMailBoxMessage(SecurityUserInfo user, Map<Integer, List<MailInfo>> boxMap, Integer mailBox) {
        List<MailInfo> mailInfos = boxMap.get(mailBox);
        if (CollUtil.isEmpty(mailInfos)) {
            return;
        }
        try {
            pushNewMailsMsg(user, mailInfos, mailBox);
        } catch (Exception e) {
            log.error("事务提交后推送新邮件消息失败, userId={}, mailBox={}, mailCount={}",
                    user.getUserId(), mailBox, mailInfos.size(), e);
        }
    }

    /**
     * 邮件发送失败后 推送邮件发送失败消息
     *
     * @param mailInfo 邮件发送信息
     */
    public void sendFailedMsg(MailInfo mailInfo) {
        // 发送失败后 推送邮件发送失败消息
        String subject = mailInfo.getSubjectSub();
        Object[] contentParams = {"您发的主题为【" + subject + "】的邮件发送失败，请去发件箱查看"};
        MessagePushParam pushParam = new MessagePushParam(Lists.newArrayList(mailInfo.getCreateBy()), mailInfo.getTenantId(), mailInfo.getOrgId());
        MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
        pushParam.setBodyParam(bodyParam);
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(mailInfo.getMailId(), BizSourceBillTypeEnum.MAIL, subject, mailInfo.getCreateBy()));
        pushParam.setIsPersistence(Boolean.FALSE);
        pushParam.setPushType(MessagePushEnum.OTHER_PUSH.getKey());
        pushParam.setMailExtJson(spliceMailExtJson(mailInfo.getAccountId(), MailFolderBoxEnum.SEND.getKey(), mailInfo.getFolderId(), mailInfo.getMailId()));
        remoteMessageInfoService.asyncPushNoTemplateMessage(MessageKeyEnum.MAIL_SEND_FAILED_MSG, pushParam);
    }


    /**
     * 接收到新邮件时 消息提醒用户
     *
     * @param user      用户信息
     * @param mailInfos 邮件信息
     */
    public void pushNewMailsMsg(SecurityUserInfo user, List<MailInfo> mailInfos, Integer mailBox) {
        if (user == null || CollUtil.isEmpty(mailInfos)) {
            return;
        }
        MailInfo firstInfo = mailInfos.get(0);
        String subject = firstInfo.getSubjectSub();
        String fromPerson = firstInfo.getFromPerson();
        if (CharSequenceUtil.isEmpty(fromPerson)) {
            fromPerson = firstInfo.getFromAddress();
        }
        Object[] contentParams = {fromPerson, subject, mailInfos.size()};
        MessagePushParam pushParam = new MessagePushParam(CollUtil.newArrayList(user.getUserId()));
        pushParam.setTenantId(user.getTenantId());
        pushParam.setOrgId(user.getOrgId());
        pushParam.setMailExtJson(spliceMailExtJson(firstInfo.getAccountId(), firstInfo.getFolderType(), firstInfo.getFolderId(), firstInfo.getMailId()));
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(firstInfo.getMailId(), BizSourceBillTypeEnum.MAIL, subject, firstInfo.getCreateBy()));
        // 不持久化
        pushParam.setIsPersistence(false);
        remoteMessageInfoService.syncPushMessage(MessageKeyEnum.NEW_MAIL_MSG, pushParam);
    }


    /**
     * 接收到新邮件时 消息提醒用户
     *
     * @param receiveInfo          邮件信息
     * @param dispensePersonName   分发人名称
     * @param accountVos           被分发人id集合
     * @param mailReceiveDispenses 分发邮件集合
     */
    public void pushDispenseMailsMsg(Integer dispenseType, MailInfo receiveInfo, String dispensePersonName,
                                     List<MailAccountVo> accountVos, List<MailReceiveDispense> mailReceiveDispenses) {
        if (CollUtil.isEmpty(accountVos) || CollUtil.isEmpty(mailReceiveDispenses)) {
            return;
        }

        String subject = receiveInfo.getSubjectSub();
        Object[] contentParams = {"您收到了" + dispensePersonName + "分发的主题为【" + subject + "】的邮件，请注意查收"};
        MessageKeyEnum keyEnum = MessageKeyEnum.DISPENSE_NEW_MAIL_MSG;
        Map<Long, MailAccountVo> accountVoMap = accountVos.stream().collect(Collectors.toMap(MailAccountVo::getAccountId, Function.identity()));
        // 分发邮件没有文件夹ID 这里给原邮件的folderId
        for (MailReceiveDispense dispense : mailReceiveDispenses) {
            MailAccountVo accountVo = accountVoMap.get(dispense.getDispenseAccountId());
            if (Objects.isNull(accountVo) || Objects.isNull(accountVo.getUserId())) {
                continue;
            }
            MessagePushParam pushParam = new MessagePushParam(Lists.newArrayList(accountVo.getUserId()), dispense.getTenantId(), dispense.getOrgId());
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(dispense.getDispenseId(), BizSourceBillTypeEnum.MAIL, subject, dispense.getCreateBy()));
            String extJson = spliceMailExtJson(accountVo.getAccountId(), MailFolderBoxEnum.INBOX.getKey(), dispenseType, receiveInfo.getFolderId(), receiveInfo.getMailId());
            pushParam.setMailExtJson(extJson);
            // 不持久化
            pushParam.setIsPersistence(false);
            remoteMessageInfoService.asyncPushNoTemplateMessage(keyEnum, pushParam);
        }
    }


    /**
     * 被分发邮件取消分发时 消息提醒用户
     *
     * @param receiveInfo        邮件信息
     * @param dispensePersonName 分发人名称
     * @param accountVos         被分发人id集合
     */
    public void pushUndoDispenseMailsMsg(MailInfo receiveInfo, String dispensePersonName, List<MailAccountVo> accountVos) {
        if (Objects.isNull(receiveInfo) || CollUtil.isEmpty(accountVos)) {
            log.info("pushUndoDispenseMailsMsg receiveInfo or accountVos is empty");
            return;
        }

        List<Long> accountUserIds = accountVos.stream().map(MailAccountVo::getUserId).filter(v -> v != null && !CommonConstants.SYSTEM_REDUNDANCY.equals(v)).collect(Collectors.toList());
        if (CollUtil.isEmpty(accountUserIds)) {
            log.info("pushUndoDispenseMailsMsg accountUserIds is empty");
            return;
        }

        String subject = receiveInfo.getSubjectSub();
        Object[] contentParams = {"主题为【" + subject + "】的邮件，已被" + dispensePersonName + "取消分发，请知悉"};
        MessageKeyEnum keyEnum = MessageKeyEnum.UNDO_DISPENSE_NEW_MAIL_MSG;
        // 取消分发邮件没有文件夹ID 这里给原邮件的folderId
        String extJson = spliceMailExtJson(receiveInfo.getAccountId(), MailFolderBoxEnum.INBOX.getKey(), MailDispenseTypeEnum.DISPENSE.getKey(), receiveInfo.getFolderId(), receiveInfo.getMailId());
        MessagePushParam pushParam = new MessagePushParam(accountUserIds, receiveInfo.getTenantId(), receiveInfo.getOrgId());
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMailExtJson(extJson);
        // 不持久化
        pushParam.setIsPersistence(false);
        remoteMessageInfoService.asyncPushNoTemplateMessage(keyEnum, pushParam);
    }


    /**
     * 接收到新线索邮件时 消息提醒用户(原始邮件)
     *
     * @param receiveInfo 邮件信息
     */
    public void pushClueMailsMsg(MailInfo receiveInfo) {
        String subject = receiveInfo.getSubjectSub();
        pushClueMailMessage(receiveInfo.getMailId(), receiveInfo.getAccountId(), receiveInfo.getTenantId(),
                receiveInfo.getOrgId(), receiveInfo.getCreateBy(), subject);
    }

    /**
     * 接收到新线索邮件时 消息提醒用户(线索邮件)
     *
     * @param clueReceiveInfo 线索邮件信息
     * @param subject         邮件主题
     */
    public void pushClueMailsMsg(MailReceiveClue clueReceiveInfo, String subject) {
        pushClueMailMessage(clueReceiveInfo.getMailId(), clueReceiveInfo.getAccountId(), clueReceiveInfo.getTenantId(),
                clueReceiveInfo.getOrgId(), clueReceiveInfo.getCreateBy(), subject);
    }

    /**
     * 推送线索邮件消息的公共方法
     *
     * @param mailId    邮件ID
     * @param accountId 账号ID
     * @param tenantId  租户ID
     * @param orgId     组织ID
     * @param createBy  创建人
     * @param subject   邮件主题
     */
    private void pushClueMailMessage(Long mailId, Long accountId, Long tenantId, Long orgId, Long createBy, String subject) {
        Object[] contentParams = {"您收到了主题为【" + subject + "】的线索邮件，请注意查收"};
        MessageKeyEnum keyEnum = MessageKeyEnum.CLUE_NEW_MAIL_MSG;
        String extJson = spliceMailExtJson(accountId, MailFolderBoxEnum.INBOX.getKey(), MailDispenseTypeEnum.CLUE.getKey(), 0L, mailId);
        MessagePushParam pushParam = new MessagePushParam(Lists.newArrayList(accountId), tenantId, orgId);
        pushParam.setBodyParam(new MessageBodyParam(contentParams));
        pushParam.setMessageJumpParamVos(pushParam.addMessageJump(mailId, BizSourceBillTypeEnum.MAIL, subject, createBy));
        pushParam.setMailExtJson(extJson);
        // 不持久化
        pushParam.setIsPersistence(false);
        remoteMessageInfoService.asyncPushNoTemplateMessage(keyEnum, pushParam);
    }

    /**
     * 异步推送无模板消息
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      消息推送参数
     * @author 杨海生
     * @since 2025-07-31
     */
    public void asyncPushNoTemplateMessage(MessageKeyEnum messageKeyEnum, MessagePushParam pushParam) {
        remoteMessageInfoService.asyncPushNoTemplateMessage(messageKeyEnum, pushParam);
    }

    private String spliceMailExtJson(Long accountId, Integer mailType, Long folderId, Long mailId) {
        return spliceMailExtJson(accountId, mailType, 0, folderId, mailId);
    }

    private String spliceMailExtJson(Long accountId, Integer mailType, Integer dispenseType, Long folderId, Long mailId) {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("accountId", String.valueOf(accountId));
        jsonObject.put("folderId", String.valueOf(folderId));
        jsonObject.put("mailId", String.valueOf(mailId));
        jsonObject.put("mailType", String.valueOf(mailType));
        jsonObject.put("dispenseType", String.valueOf(dispenseType));
        return jsonObject.toString();
    }


}
