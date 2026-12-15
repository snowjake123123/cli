package com.huake.erp.message.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.dao.MessageInfoMapper;
import com.huake.erp.message.event.MessageDispatchEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;
import com.huake.erp.message.entity.MessageInfo;
import com.huake.erp.message.entity.MessageJump;
import com.huake.erp.message.entity.MessageRecord;
import com.huake.erp.message.entity.MessageTemplate;
import com.huake.erp.message.enums.NotifyChannelEnum;
import com.huake.erp.message.utils.AppMessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessageJumpParamVo;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.message.vo.PopupMessage;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserClient;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 消息内容表(MessageInfo)表服务实现类
 *
 * @author sunxk
 * @since 2023-03-29
 */
@Service
@Slf4j
public class MessageInfoService extends ServiceImpl<MessageInfoMapper, MessageInfo> {

    @Resource
    private MessageRecordService messageRecordService;
    @Resource
    private MessageInfoMapper messageInfoMapper;
    @Resource
    private MessageTemplateService messageTemplateService;
    @Resource
    private MessageJumpService messageJumpService;
    @Resource
    private MessageInfoLangService messageInfoLangService;
    @Resource
    private NotifyMuteService notifyMuteService;
    @Resource
    private ApplicationEventPublisher eventPublisher;

    IService sysUserService = SpringUtil.getBean("sysUserService");
    IService sysUserClientService = SpringUtil.getBean("sysUserClientService");

    /**
     * 推送消息
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      实例对象
     */
    public void pushMessage(MessageKeyEnum messageKeyEnum, MessagePushParam pushParam) {
        MessageInfo messageInfo = buildMessage(messageKeyEnum, pushParam);
        if (ObjectUtil.isNull(messageInfo)) {
            return;
        }
        persistMessage(messageInfo, pushParam);

        // 持久化与业务事务一致；Redis/App只在提交后发送，无事务调用保持即时行为。
        eventPublisher.publishEvent(new MessageDispatchEvent(messageInfo,
                pushParam.getMessageJumpParamVos() == null ? List.of() : List.copyOf(pushParam.getMessageJumpParamVos())));
    }

    /**
     * 业务事务提交后才推送即时消息，事务回滚时不向客户端显示成功通知。
     *
     * @param event 待推送的消息内容及页面跳转信息
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void dispatchCommitted(MessageDispatchEvent event) {
        MessageInfo messageInfo = event.message();
        try {
            // 消息发送
            PopupMessage message = new PopupMessage();
            BeanUtil.copyProperties(messageInfo, message);
            message.setPushType(0);
            message.setOrgId(messageInfo.getOrgId());
            message.setIsJump(messageInfo.getMessageKeyEnum().getIsJump());
            message.setMsgType(messageInfo.getMessageType());
            message.setMsgKey(messageInfo.getMessageKeyEnum().getMsgKey());
            message.setMailExtJson(messageInfo.getMailExtJson());
            message.setMessageJumpList(event.jumps());
            // 存redis
            saveTemporary(message, messageInfo.getTenantId());

        } catch (Exception e) {
            log.error("消息推送异常", e);
        }

        // app端消息推送
        if (MessageKeyEnum.appSupportMessagePushKey(messageInfo.getMessageKeyEnum())) {
            try {
                sendAppPush(messageInfo);
            } catch (Exception e) {
                // 业务数据已经提交，App推送失败只记录错误；用户仍可在站内消息中读取通知。
                log.error("提交后App消息推送失败，messageId={}", messageInfo.getMessageId(), e);
            }
        }
    }

    /**
     * 按需持久化消息内容、跳转、多语言与接收人记录。
     *
     * @param messageInfo 消息内容
     * @param pushParam   实例对象
     */
    private void persistMessage(MessageInfo messageInfo, MessagePushParam pushParam) {
        // 保存消息发送内容
        messageInfo.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        messageInfo.setCreateTime(new Date());
        // 判断是否持久化
        if (!Boolean.TRUE.equals(messageInfo.getIsPersistence())) {
            return;
        }
        this.messageInfoMapper.insert(messageInfo);

        // 设置跳转信息
        List<MessageJump> messageJumps = buildMessageJump(messageInfo.getMessageId(), pushParam.getMessageJumpParamVos());
        if (CollUtil.isNotEmpty(messageJumps)) {
            // 分批保存
            List<List<MessageJump>> partition = Lists.partition(messageJumps, 500);
            partition.forEach(messageJumpService.getBaseMapper()::insertBatchSomeColumn);
        }
        // 多语言消息生成
        messageInfoLangService.saveBatchLang(messageInfo, pushParam);

        // 生成消息记录
        saveMessageRecord(messageInfo.getDestinationIds(), messageInfo.getMessageId(), messageInfo.getTenantId());
    }

    /**
     * 在业务待发事务内只创建一次站内消息，返回已渲染载荷，渠道投递由提交后的补偿任务执行。
     */
    @Transactional(rollbackFor = Exception.class)
    public PopupMessage prepareReliableMessage(MessageKeyEnum key, MessagePushParam pushParam) {
        MessageInfo info = buildMessage(key, pushParam);
        if (info == null) {
            throw new IllegalStateException("Message template missing: " + key.getMsgKey());
        }
        persistMessage(info, pushParam);
        PopupMessage message = new PopupMessage();
        BeanUtil.copyProperties(info, message);
        message.setToIds(info.getDestinationIds());
        message.setPushType(0);
        message.setIsJump(key.getIsJump());
        message.setMsgType(info.getMessageType());
        message.setMsgKey(key.getMsgKey());
        message.setMessageJumpList(pushParam.getMessageJumpParamVos());
        return message;
    }

    /**
     * 投递已持久化的弹窗载荷；队列写入异常原样返回调用方，不重复创建站内消息。
     */
    public void pushPreparedPopup(PopupMessage message, Long tenantId) {
        saveTemporary(message, tenantId);
    }

    /**
     * 投递已持久化的手机载荷；返回网关实际受理结果，静音或无客户端视为无需投递。
     */
    public boolean pushPreparedApp(MessageKeyEnum key, PopupMessage message, Long tenantId) {
        MessageInfo info = new MessageInfo();
        info.setToIds(CollUtil.join(message.getToIds(), StrPool.COMMA));
        info.setMessageKeyEnum(key);
        info.setTenantId(tenantId);
        info.setMsgTitle(message.getMsgTitle());
        info.setMsgContent(message.getMsgContent());
        info.setMailExtJson(message.getMailExtJson());
        return sendAppPush(info);
    }

    /**
     * 推送消息到 APP 端。
     *
     * <p>与 {@link #pushMessage(MessageKeyEnum, MessagePushParam)} 同样按需持久化站内信，
     * 但不做 Redis 临时消息存储，仅向 APP 推送。</p>
     *
     * @param messageKeyEnum 消息key
     * @param pushParam      实例对象
     */
    public void pushToApp(MessageKeyEnum messageKeyEnum, MessagePushParam pushParam) {
        MessageInfo messageInfo = buildMessage(messageKeyEnum, pushParam);
        if (ObjectUtil.isNull(messageInfo)) {
            return;
        }
        persistMessage(messageInfo, pushParam);
        log.info("App 消息推送，消息标题：" + messageInfo.getMsgTitle());
        sendAppPush(messageInfo);
    }

    /**
     * 按接收人查询其绑定的客户端标识并推送消息；关闭了该类手机推送的接收人不推送。
     *
     * @param messageInfo 消息内容
     */
    private boolean sendAppPush(MessageInfo messageInfo) {
        List<Long> destinationIds = messageInfo.getDestinationIds();
        Set<Long> mutedUserIds = notifyMuteService.mutedUsers(messageInfo.getTenantId(),
                messageInfo.getMessageKeyEnum().getMsgKey(), NotifyChannelEnum.APP, destinationIds);
        List<Long> receiverIds = destinationIds.stream().filter(userId -> !mutedUserIds.contains(userId)).toList();
        if (CollUtil.isEmpty(receiverIds)) {
            return true;
        }
        List<SysUserClient> userLists = ReflectUtil.invoke(sysUserClientService, "selectListByUserIdsAndTenantId", receiverIds, messageInfo.getTenantId());
        if (CollUtil.isNotEmpty(userLists)) {
            List<String> list = userLists.stream().map(SysUserClient::getClientId).filter(Objects::nonNull).toList();
            if (list.isEmpty()) {
                return true;
            }
            return Boolean.TRUE.equals(AppMessagePushUtil.sendPush(list, messageInfo.getMsgTitle(),
                    messageInfo.getMsgContent(), messageInfo.getMailExtJson()));
        }
        return true;
    }


    /**
     * 构建跳转信息
     *
     * @param messageId           消息id
     * @param messageJumpParamVos 跳转信息
     * @return 跳转的信息
     */
    private List<MessageJump> buildMessageJump(Long messageId, List<MessageJumpParamVo> messageJumpParamVos) {
        if (CollUtil.isEmpty(messageJumpParamVos)) {
            return null;
        }
        return messageJumpParamVos.stream().map(messageJumpParamVo -> {
            MessageJump messageJump = new MessageJump();
            messageJump.setMessageId(messageId);
            messageJump.setBillType(messageJumpParamVo.getBillType());
            messageJump.setSourceBillType(messageJumpParamVo.getSourceBillType());
            messageJump.setBillId(messageJumpParamVo.getBillId());
            messageJump.setKeyword(messageJumpParamVo.getKeyword());
            messageJump.setCreateBy(messageJumpParamVo.getCreateBy());
            return messageJump;
        }).collect(Collectors.toList());
    }


    /**
     * 消息推送
     *
     * @param messageKeyEnum msgKey
     * @param pushParam      消息内容参数
     * @return msg
     */
    private MessageInfo buildMessage(MessageKeyEnum messageKeyEnum, MessagePushParam pushParam) {
        // 查询消息模板配置的消息内容
        MessageTemplate messageTemplate = messageTemplateService.queryByKey(messageKeyEnum.getMsgKey());
        if (Objects.isNull(messageTemplate)) {
            log.error("{}:消息模板未配置, 消息推送失败 ：{}", messageKeyEnum.getMsgTitle(), pushParam.getBodyParam());
            return null;
        }
        MessageInfo messageInfo = new MessageInfo();
        messageInfo.setMessageKeyEnum(messageKeyEnum);
        messageInfo.setIsPersistence(pushParam.getIsPersistence());
        // 系统发送
        messageInfo.setFromId(CommonConstants.SYSTEM_BY);
        // 过滤 null 接收人后再拼接：Hutool 的 CollUtil.join 会把 null 元素渲染成字符串 "null"，
        // 落库后解析会抛 NumberFormatException
        messageInfo.setToIds(CollUtil.join(CollUtil.removeNull(pushParam.getToIds()), StrPool.COMMA));

        // 消息体
        MessageBodyParam bodyParam = pushParam.getBodyParam();
        messageInfo.setTemplateId(messageTemplate.getTemplateId());
        messageInfo.setMsgTitle(messageTemplate.getMessageTitle());
        if (CharSequenceUtil.isNotBlank(pushParam.getMailExtJson())) {
            messageInfo.setMailExtJson(pushParam.getMailExtJson());
        }
        String msgContent = messageInfoLangService.formatTemplate(messageTemplate.getMessageContent(), bodyParam.getContentParams());
        messageInfo.setMsgContent(msgContent);
        messageInfo.setTenantId(pushParam.getTenantId());
        messageInfo.setOrgId(pushParam.getOrgId());
        return messageInfo;
    }

    /**
     * 保存消息 - 临时，仅redis，拉取后消失
     */
    public void saveTemporary(PopupMessage message, Long tenantId) {
        // 审批消息需要特殊处理
        Map<Long, Long> userIdMap = Maps.newHashMap();
        if (MessageKeyEnum.APPROVE_MESSAGE_KEY_LIST.contains(message.getMsgKey())) {
            List<SysUser> userLists = ReflectUtil.invoke(sysUserService, "getUserByIds", message.getToIds());
            userIdMap.putAll(userLists.stream().collect(Collectors.toMap(SysUser::getUserId, SysUser::getAccountId, (usr1, usr2) -> usr1)));
        }
        // 关闭了该类弹窗提醒的接收人收到静默副本：前端照常刷新未读数与页面，但不弹窗
        Set<Long> mutedUserIds = notifyMuteService.mutedUsers(tenantId, message.getMsgKey(), NotifyChannelEnum.POPUP, message.getToIds());
        PopupMessage silentMessage = mutedUserIds.isEmpty() ? null : toSilent(message);

        for (Long userId : message.getToIds()) {
            // 忽略系统制单人
            if (CommonConstants.SYSTEM_BY.equals(userId)) {
                continue;
            }
            String key = RedisDataKeyEnum.MESSAGE_TEMPORARY.getRealKey(
                    tenantId, message.getOrgId(), userId);
            // 审批重置key
            if (MessageKeyEnum.APPROVE_MESSAGE_KEY_LIST.contains(message.getMsgKey())) {
                String newKey = RedisDataKeyEnum.MESSAGE_TEMPORARY.getRealKey(tenantId, userIdMap.get(userId));
                if (StringUtils.isNotBlank(newKey)) {
                    key = newKey;
                }
            }
            RedisUtil.listRightPush(key, mutedUserIds.contains(userId) ? silentMessage : message);
        }
    }

    /**
     * 复制一份静默弹窗消息，不修改原对象
     *
     * @param message 弹窗消息
     * @return 静默副本
     */
    static PopupMessage toSilent(PopupMessage message) {
        PopupMessage silentMessage = BeanUtil.copyProperties(message, PopupMessage.class);
        silentMessage.setSilent(true);
        return silentMessage;
    }

    /**
     * 撤回消息
     */
    public void deleteTemporary(List<Long> userIds, Long tenantId, Long orgId, Long messageId) {
        for (Long userId : userIds) {
            String key = RedisDataKeyEnum.MESSAGE_TEMPORARY.getRealKey(tenantId, orgId, userId);
            List<PopupMessage> pmList = RedisUtil.listRange(key, 0, -1);
            List<PopupMessage> removes = pmList.stream().filter(pm -> Objects.nonNull(pm.getMessageId())
                    && messageId.equals(pm.getMessageId())).toList();
            for (PopupMessage pm : removes) {
                RedisUtil.listRemove(key, 1, pm);
            }
        }
    }

    /**
     * 保存消息记录
     *
     * @param destinationIds 消息接收者
     * @param messageId      消息id
     */
    private void saveMessageRecord(List<Long> destinationIds, Long messageId, Long tenantId) {
        List<MessageRecord> records = Lists.newArrayList();
        Date createTime = new Date();
        for (Long destinationId : destinationIds) {
            // 忽略系统制单人
            if (CommonConstants.SYSTEM_BY.equals(destinationId)) {
                continue;
            }
            MessageRecord messageRecord = new MessageRecord();
            messageRecord.setMessageId(messageId);
            messageRecord.setIsRead(false);
            messageRecord.setIsRecycle(false);
            messageRecord.setCreateTime(createTime);
            messageRecord.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
            messageRecord.setTenantId(tenantId);
            messageRecord.setUserId(destinationId);
            records.add(messageRecord);
        }
        if (CollUtil.isNotEmpty(records)) {
            messageRecordService.saveBatch(records);
        }
    }


    /**
     * 通过主键删除数据
     *
     * @param ids 主键
     * @return 是否成功
     */
    public BaseResult<Object> deleteByIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        return BaseResult.ofSuccess(baseMapper.logicBatchDelete(ids));
    }

    /**
     * 删除可跳转消息的所有消息信息
     *
     * @param objectIds  单据id列表
     * @param objectType 单据类型
     */
    public void deleteMessageByBillIdsAndBillType(List<Long> objectIds, Integer objectType) {
        // 根据消息跳转表单据id和单据类型获取messageId
        List<MessageJump> messageJumps = messageJumpService.getTemplateIdByBillIdAndBillType(objectIds, objectType);
        if (CollUtil.isEmpty(messageJumps)) {
            return;
        }
        List<Long> messageIds = messageJumps.stream().map(MessageJump::getMessageId).toList();
        // 获取messageId对应的messageRecord
        List<MessageRecord> messageRecords = messageRecordService.getRecordIdsByMessageIds(messageIds);
        if (CollUtil.isNotEmpty(messageRecords)) {
            Map<Long, List<Long>> collect = messageRecords.stream()
                    .collect(Collectors.groupingBy(
                            MessageRecord::getMessageId,
                            Collectors.mapping(
                                    MessageRecord::getUserId,
                                    Collectors.toList()
                            )
                    ));
            // 移除redis相关信息
            SecurityUserInfo user = SecurityUtil.getUser();
            for (Map.Entry<Long, List<Long>> entry : collect.entrySet()) {
                deleteTemporary(entry.getValue(), user.getTenantId(), user.getOrgId(), entry.getKey());
            }

            // 删除messageRecord
            messageRecordService.deleteByIds(messageRecords.stream().map(MessageRecord::getRecordId).toList());
        }

        // 删除messageJumps
        messageJumpService.getBaseMapper().deleteByIds(messageJumps.stream().map(MessageJump::getJumpId).toList());

        // 获取messageId对应的messageInfo（中英文）
        messageInfoLangService.removeByMessageIds(messageIds);
        baseMapper.deleteByIds(messageIds);
    }
}

