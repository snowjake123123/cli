package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizChatMessageMapper;
import com.huake.erp.business.dao.BizChatMessageReceiptMapper;
import com.huake.erp.business.dao.inq.InqSaleInquiryMapper;
import com.huake.erp.business.entity.BizChatGroup;
import com.huake.erp.business.entity.BizChatMessage;
import com.huake.erp.business.entity.BizChatMessageReceipt;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.service.inq.InqInquiryMessageCountService;
import com.huake.erp.business.vo.resp.BizChatMemberVo;
import com.huake.erp.business.vo.resp.BizChatMessageReceiptDetailVo;
import com.huake.erp.business.vo.resp.BizChatMessageReceiptSummaryVo;
import com.huake.erp.business.vo.resp.BizChatMessageReceiptUserVo;
import com.huake.erp.business.vo.resp.BizChatMessageVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.HuakeJsonUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.enums.MessagePushEnum;
import com.huake.erp.message.enums.MessageTypeEnum;
import com.huake.erp.message.service.MessageInfoService;
import com.huake.erp.message.vo.PopupMessage;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 聊天记录表(BizChatMessage)表服务实现类
 *
 * @author sunxk
 * @since 2023-03-27
 */
@Service
@Slf4j
public class BizChatMessageService extends ServiceImpl<BizChatMessageMapper, BizChatMessage> {

    @Resource
    private BizChatGroupService chatGroupService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysFileRelatedService fileRelatedService;
    @Resource
    private BizChatMessageMapper chatMessageMapper;
    @Resource
    private BizChatMessageReceiptMapper chatMessageReceiptMapper;
    @Resource
    private BizChatMemberService chatMemberService;
    @Resource
    private MessageInfoService messageInfoService;
    @Resource
    private InqSaleInquiryMapper inqSaleInquiryMapper;
    @Resource
    private InqInquiryMessageCountService inqInquiryMessageCountService;
    @Resource
    private I18nConverter i18nConverter;


    /**
     * 聊天记录列表查询
     *
     * @param billId 单据id
     * @return 查询结果
     */
    public BaseResult<List<BizChatMessageVo>> getMessageList(Long billId,
                                                             boolean includeRecalled,
                                                             boolean includeReadReceipt) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BizChatGroup group = chatGroupService.checkChatGroupByBillId(billId, false);
        if (!chatMemberService.checkMemberInGroup(group.getGroupId(), user.getUserId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CHAT_MEMBER_NOT_IN_GROUP);
        }
        List<BizChatMessageVo> chatMessages = chatMessageMapper.getList(billId, includeRecalled);
        if (CollUtil.isEmpty(chatMessages)) {
            return BaseResult.ofSuccess(new ArrayList<>());
        }
        // 处理消息发送者头像、用户名、英文名、发送附件等信息
        Set<Long> userIds = chatMessages.stream().map(BizChatMessage::getUserId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> quotedUserIds = chatMessages.stream().map(BizChatMessage::getQuotedUserId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        userIds.addAll(quotedUserIds);
        List<SysUser> sysUsers = sysUserService.getUserByIds(Lists.newArrayList(userIds));
        Map<Long, SysUser> userMap = sysUsers.stream()
                .collect(Collectors.toMap(SysUser::getUserId, Function.identity()));
        chatMessages.forEach(msg -> {
            // 消息发送者头像等字段
            Long userId = msg.getUserId();
            if (userMap.containsKey(userId)) {
                SysUser sysUser = userMap.get(userId);
                msg.setUserName(sysUser.getRealName());
                msg.setUserEnName(sysUser.getUserEnName());
            }
            Long quotedUserId = msg.getQuotedUserId();
            if (userMap.containsKey(quotedUserId)) {
                SysUser sysUser = userMap.get(quotedUserId);
                msg.setQuotedUserName(sysUser.getRealName());
                msg.setQuotedUserEnName(sysUser.getUserEnName());
            }
            maskRecalledContent(msg, user.getUserId());
        });

        // 处理聊天组成员头像、聊天附件
        dealChatMessageFiles(billId, chatMessages, userIds);
        if (includeReadReceipt) {
            fillReceiptSummaries(chatMessages, user);
        }
        return BaseResult.ofSuccess(chatMessages);
    }

    private void maskRecalledContent(BizChatMessageVo message, Long currentUserId) {
        if (Objects.equals(message.getMessageStatus(), 1)) {
            if (Objects.equals(message.getUserId(), currentUserId) && Objects.equals(message.getMessageType(), 0)) {
                message.setReeditContent(message.getContent());
            }
            message.setContent(null);
            message.setFile(null);
        }
        if (Objects.equals(message.getQuotedMessageStatus(), 1)) {
            message.setQuotedContent(null);
            message.setQuotedRelatedId(null);
            message.setQuotedFile(null);
        }
    }

    private void fillReceiptSummaries(List<BizChatMessageVo> chatMessages, SecurityUserInfo user) {
        List<Long> messageIds = chatMessages.stream()
                .filter(message -> Objects.equals(message.getUserId(), user.getUserId()))
                .filter(message -> !Objects.equals(message.getMessageStatus(), 1))
                .map(BizChatMessage::getMessageId)
                .filter(Objects::nonNull)
                .toList();
        if (CollUtil.isEmpty(messageIds)) {
            return;
        }
        Map<Long, BizChatMessageReceiptSummaryVo> summaryMap = chatMessageReceiptMapper
                .summaries(user.getTenantId(), user.getOrgId(), user.getUserId(), messageIds)
                .stream().collect(Collectors.toMap(BizChatMessageReceiptSummaryVo::getMessageId, Function.identity()));
        chatMessages.forEach(message -> {
            BizChatMessageReceiptSummaryVo summary = summaryMap.get(message.getMessageId());
            if (summary == null || summary.getReceiptCount() == null || summary.getReceiptCount() == 0) {
                return;
            }
            int recipientCount = Objects.requireNonNullElse(summary.getRecipientCount(), 0);
            int readCount = Objects.requireNonNullElse(summary.getReadCount(), 0);
            int unreadCount = Objects.requireNonNullElse(summary.getUnreadCount(), 0);
            message.setReceiptTracked(true);
            message.setRecipientCount(recipientCount);
            message.setReadCount(readCount);
            message.setUnreadCount(unreadCount);
            message.setAllRead(recipientCount > 0 && unreadCount == 0);
        });
    }

    private void dealChatMessageFiles(Long billId, List<BizChatMessageVo> chatMessages, Set<Long> userIds) {
        List<BizFileResp> filesData = fileRelatedSearchService.getFullFileByObjId(billId);
        Map<Long, BizFileResp> fileMap = filesData.stream().collect(Collectors.toMap(BizFileResp::getRelatedId, Function.identity()));
        Map<Long, String> userAvatarMap = sysAccountService.getAvatarMapByUserIds(Lists.newArrayList(userIds));
        chatMessages.forEach(msg -> {
            // 消息附件
            if (!Objects.equals(msg.getMessageStatus(), 1) && fileMap.containsKey(msg.getRelatedId())) {
                msg.setFile(fileMap.get(msg.getRelatedId()));
            }
            if (!Objects.equals(msg.getQuotedMessageStatus(), 1) && fileMap.containsKey(msg.getQuotedRelatedId())) {
                msg.setQuotedFile(fileMap.get(msg.getQuotedRelatedId()));
            }
            // 消息发送者头像等字段
            msg.setUserAvatar(userAvatarMap.getOrDefault(msg.getUserId(), ""));
            // 引用消息发送者头像
            msg.setQuotedUserAvatar(userAvatarMap.getOrDefault(msg.getQuotedUserId(), ""));
        });
    }

    /**
     * 新增数据
     *
     * @param chatMessage 实例对象
     * @return 实例对象
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<List<BizChatMessage>> addMessage(Long billId, BizChatMessage chatMessage) {
        if ((chatMessage.getMessageType() == 1 || chatMessage.getMessageType() == 2)
                && (chatMessage.getFileReq() == null || CollUtil.isEmpty(chatMessage.getFileReq().getAddFileList()))) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CHAT_ATTACHMENT_CANNOT_BE_EMPTY);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Long userId = user.getUserId();
        Long orgId = user.getOrgId();
        Long notificationExcludedUserId = Objects.requireNonNullElse(chatMessage.getUserId(), userId);
        chatMessage.setUserId(userId);
        chatMessage.setOrgId(orgId);
        BizChatGroup chatGroup = chatGroupService.checkChatGroupByBillId(billId, true);
        chatMessage.setGroupId(chatGroup.getGroupId());
        List<BizChatMemberVo> members = chatGroup.getMembers();
        List<Long> activeMemberUserIds = members.stream().filter(i -> Boolean.FALSE.equals(i.getIsRemove()))
                .map(BizChatMemberVo::getUserId).filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (CollUtil.isEmpty(activeMemberUserIds) || !activeMemberUserIds.contains(userId)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CHAT_MEMBER_NOT_IN_GROUP);
        }
        List<Long> recipientUserIds = activeMemberUserIds.stream()
                .filter(memberUserId -> !Objects.equals(memberUserId, notificationExcludedUserId))
                .collect(Collectors.toList());
        List<NotificationPlan> notificationPlans = buildNotificationPlans(billId, chatGroup, recipientUserIds);
        BizFileReq fileReq = chatMessage.getFileReq();
        if (Objects.nonNull(fileReq) && CollUtil.isNotEmpty(fileReq.getAddFileList())) {
            for (SysFileRelated fileRelated : fileReq.getAddFileList()) {
                fileRelated.setObjId(billId);
                fileRelated.setObjType(FileObjTypeEnum.CHAT_MESSAGE_FILE.getObjType());
                fileRelated.setRelatedId(IdWorker.getId());
            }
            sysFileService.updateFileRelated(fileReq, billId);
            // 聊天一次只能发送一个附件
            chatMessage.setRelatedId(fileReq.getAddFileList().get(0).getRelatedId());
        }
        // 保存聊天记录
        chatMessage.setMessageId(IdWorker.getId());
        chatMessage.setMessageStatus(0);
        this.chatMessageMapper.insert(chatMessage);
        saveReceipts(chatMessage, user, notificationPlans);

        BizChatMessageVo messageVo = new BizChatMessageVo();
        BeanUtil.copyProperties(chatMessage, messageVo);
        messageVo.setCreateBy(userId);
        messageVo.setBillType(chatGroup.getBillType());
        notificationPlans.forEach(plan -> {
            inqInquiryMessageCountService.addUnreadMessage(plan.billId(), plan.toIds(), user);
        });
        sendTemporaryMessagesAfterCommit(user, messageVo, notificationPlans);
        return BaseResult.ofSuccess();
    }

    private List<NotificationPlan> buildNotificationPlans(Long billId,
                                                          BizChatGroup chatGroup,
                                                          List<Long> recipientUserIds) {
        List<NotificationPlan> plans = new ArrayList<>();
        BizSourceBillTypeEnum billType = BizSourceBillTypeEnum.getByValue(chatGroup.getBillType());
        if (billType == BizSourceBillTypeEnum.INQ_SALE_INQUIRY) {
            InqSaleInquiry inquiry = inqSaleInquiryMapper.selectById(chatGroup.getBillId());
            if (Objects.isNull(inquiry)) {
                throw new ServiceException(BusinessCenterErrorCode.CHAT_GROUP_NOT_EXIST);
            }
            Long preparedBy = inquiry.getPreparedBy();
            if (!recipientUserIds.contains(preparedBy)) {
                addNotificationPlan(plans, recipientUserIds, inquiry.getPurInquiryId(), MessageKeyEnum.INQ_CHAT_MSG_PURCHASE);
            } else if (recipientUserIds.size() == 1) {
                addNotificationPlan(plans, recipientUserIds, inquiry.getInquiryId(), MessageKeyEnum.INQ_CHAT_MSG_SALE);
            } else {
                addNotificationPlan(plans, CollUtil.toList(preparedBy), inquiry.getInquiryId(), MessageKeyEnum.INQ_CHAT_MSG_SALE);
                List<Long> purchaseRecipients = recipientUserIds.stream()
                        .filter(id -> !Objects.equals(id, preparedBy)).toList();
                addNotificationPlan(plans, purchaseRecipients, inquiry.getPurInquiryId(), MessageKeyEnum.INQ_CHAT_MSG_PURCHASE);
            }
            return plans;
        }
        MessageKeyEnum messageKey = MessageKeyEnum.CHAT_MSG_SALE;
        if (billType == BizSourceBillTypeEnum.AFTER_SALES_ORDER) {
            messageKey = MessageKeyEnum.CHAT_MSG_AFTER_SALE;
        } else if (billType == BizSourceBillTypeEnum.PURCHASE_INQUIRY_SHEET) {
            messageKey = MessageKeyEnum.CHAT_MSG_PURCHASE;
        }
        addNotificationPlan(plans, recipientUserIds, billId, messageKey);
        return plans;
    }

    private void addNotificationPlan(List<NotificationPlan> plans,
                                     List<Long> toIds,
                                     Long billId,
                                     MessageKeyEnum messageKey) {
        if (CollUtil.isEmpty(toIds) || billId == null || messageKey == null) {
            return;
        }
        plans.add(new NotificationPlan(toIds.stream().filter(Objects::nonNull).distinct().toList(), billId, messageKey));
    }

    private void saveReceipts(BizChatMessage chatMessage,
                              SecurityUserInfo user,
                              List<NotificationPlan> notificationPlans) {
        Set<Long> receiptUserIds = notificationPlans.stream()
                .flatMap(plan -> plan.toIds().stream())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        receiptUserIds.add(user.getUserId());
        Date now = Objects.requireNonNullElse(chatMessage.getCreateTime(), new Date());
        List<BizChatMessageReceipt> receipts = receiptUserIds.stream().map(receiptUserId -> {
            BizChatMessageReceipt receipt = new BizChatMessageReceipt();
            receipt.setId(IdWorker.getId());
            receipt.setTenantId(user.getTenantId());
            receipt.setOrgId(user.getOrgId());
            receipt.setGroupId(chatMessage.getGroupId());
            receipt.setMessageId(chatMessage.getMessageId());
            receipt.setUserId(receiptUserId);
            receipt.setIsRead(Objects.equals(receiptUserId, user.getUserId()));
            receipt.setReadTime(Objects.equals(receiptUserId, user.getUserId()) ? now : null);
            receipt.setDeleteFlag(0);
            receipt.setCreateBy(user.getUserId());
            receipt.setCreateTime(now);
            receipt.setUpdateBy(user.getUserId());
            receipt.setUpdateTime(now);
            return receipt;
        }).toList();
        chatMessageReceiptMapper.batchInsert(receipts);
    }

    private void sendTemporaryMessagesAfterCommit(SecurityUserInfo user,
                                                  BizChatMessageVo messageVo,
                                                  List<NotificationPlan> plans) {
        Runnable send = () -> plans.forEach(plan -> {
            try {
                saveTemporaryMessage(user, plan.toIds(), messageVo, plan.billId(), plan.messageKey());
            } catch (Exception exception) {
                log.error("聊天消息临时通知发送失败，messageId：{}，billId：{}",
                        messageVo.getMessageId(), plan.billId(), exception);
            }
        });
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }


    /**
     * 消息提醒发送
     */
    private void saveTemporaryMessage(SecurityUserInfo user,
                                      List<Long> toIds,
                                      BizChatMessageVo messageVo,
                                      Long billId,
                                      MessageKeyEnum messageKeyEnum) {

        if (CollUtil.isEmpty(toIds) || Objects.isNull(messageKeyEnum)) {
            return;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        PopupMessage message = new PopupMessage();
        message.setMessageId(messageVo.getMessageId());
        message.setFromId(user.getUserId());
        message.setOrgId(user.getOrgId());
        message.setToIds(toIds);
        // 询价聊天消息类型默认为业务消息
        message.setMsgType(MessageTypeEnum.BUSINESS.getKey());

        message.setMsgKey(messageKeyEnum.getMsgKey());
        message.setMsgTitle(messageKeyEnum.getMsgTitle());
        // 询价单聊天消息，弹窗内容前加上发送人名字
        BizChatMessageVo contentVo = new BizChatMessageVo();
        BeanUtil.copyProperties(messageVo, contentVo);
        contentVo.setBillId(billId);
        if (1 == contentVo.getMessageType()) {
            contentVo.setContent(i18nConverter.convertConstant(CommonConstants.RECEIVE_A_IMG, locale));
        }
        if (2 == contentVo.getMessageType()) {
            contentVo.setContent(i18nConverter.convertConstant(CommonConstants.RECEIVE_A_FILE, locale));
        }
        if (messageKeyEnum == MessageKeyEnum.INQ_CHAT_MSG_SALE || messageKeyEnum == MessageKeyEnum.INQ_CHAT_MSG_PURCHASE) {
            String senderName = user.getRealName();
            String originalContent = contentVo.getContent();
            if (senderName != null && !senderName.isEmpty() && originalContent != null && !originalContent.isEmpty()) {
                contentVo.setContent(senderName + "：" + originalContent);
            }
        }
        message.setMsgContent(HuakeJsonUtil.toJsonStr(contentVo));
        message.setIsJump(messageKeyEnum.getIsJump());
        message.setMessageJumpList(message.addMessageJump(billId, messageKeyEnum.getBillTypeEnum(), null, messageVo.getCreateBy()));
        message.setPushType(MessagePushEnum.CHAT_PUSH.getKey());
        // 存redis
        messageInfoService.saveTemporary(message, user.getTenantId());
    }

    public BaseResult<Integer> markAllRead(Long billId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BizChatGroup group = chatGroupService.checkChatGroupByBillId(billId, false);
        if (!chatMemberService.checkMemberInGroup(group.getGroupId(), user.getUserId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CHAT_MEMBER_NOT_IN_GROUP);
        }
        int count = chatMessageReceiptMapper.markAllRead(user.getTenantId(), user.getOrgId(),
                group.getGroupId(), user.getUserId());
        return BaseResult.ofSuccess(count);
    }

    public BaseResult<BizChatMessageReceiptDetailVo> getReceiptDetail(Long billId, Long messageId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BizChatGroup group = chatGroupService.checkChatGroupByBillId(billId, false);
        if (!chatMemberService.checkMemberInGroup(group.getGroupId(), user.getUserId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CHAT_MEMBER_NOT_IN_GROUP);
        }
        BizChatMessage message = chatMessageMapper.selectIncludingRecalled(messageId);
        if (message == null || !Objects.equals(message.getGroupId(), group.getGroupId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (!Objects.equals(message.getUserId(), user.getUserId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CHAT_MESSAGE_ONLY_SENDER_CAN_OPERATE);
        }
        BizChatMessageReceiptDetailVo detail = new BizChatMessageReceiptDetailVo();
        List<BizChatMessageReceiptSummaryVo> summaries = chatMessageReceiptMapper.summaries(
                user.getTenantId(), user.getOrgId(), user.getUserId(), CollUtil.toList(messageId));
        if (CollUtil.isEmpty(summaries) || summaries.get(0).getReceiptCount() == null
                || summaries.get(0).getReceiptCount() == 0) {
            return BaseResult.ofSuccess(detail);
        }
        BizChatMessageReceiptSummaryVo summary = summaries.get(0);
        int recipientCount = Objects.requireNonNullElse(summary.getRecipientCount(), 0);
        int readCount = Objects.requireNonNullElse(summary.getReadCount(), 0);
        int unreadCount = Objects.requireNonNullElse(summary.getUnreadCount(), 0);
        detail.setReceiptTracked(true);
        detail.setRecipientCount(recipientCount);
        detail.setReadCount(readCount);
        detail.setUnreadCount(unreadCount);
        detail.setAllRead(recipientCount > 0 && unreadCount == 0);
        List<BizChatMessageReceiptUserVo> receiptUsers = chatMessageReceiptMapper.users(
                user.getTenantId(), user.getOrgId(), messageId, user.getUserId());
        if (CollUtil.isNotEmpty(receiptUsers)) {
            Map<Long, String> avatarMap = sysAccountService.getAvatarMapByUserIds(
                    receiptUsers.stream().map(BizChatMessageReceiptUserVo::getUserId).toList());
            receiptUsers.forEach(receiptUser -> receiptUser.setUserAvatar(
                    avatarMap.getOrDefault(receiptUser.getUserId(), "")));
        }
        detail.setReadUsers(receiptUsers.stream().filter(item -> Boolean.TRUE.equals(item.getRead())).toList());
        detail.setUnreadUsers(receiptUsers.stream().filter(item -> !Boolean.TRUE.equals(item.getRead())).toList());
        return BaseResult.ofSuccess(detail);
    }


    /**
     * 通过主键删除数据
     *
     * @param billId    询价单id
     * @param messageId 主键
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> deleteMessage(Long billId, Long messageId) {
        if (Objects.isNull(messageId)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        BizChatGroup group = chatGroupService.checkChatGroupByBillId(billId, false);
        SecurityUserInfo user = SecurityUtil.getUser();
        if (!chatMemberService.checkMemberInGroup(group.getGroupId(), user.getUserId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CHAT_MEMBER_NOT_IN_GROUP);
        }
        BizChatMessage chatMessage = chatMessageMapper.selectIncludingRecalled(messageId);
        if (Objects.isNull(chatMessage) || !Objects.equals(chatMessage.getGroupId(), group.getGroupId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }
        if (!Objects.equals(chatMessage.getUserId(), user.getUserId())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CHAT_MESSAGE_ONLY_SENDER_CAN_OPERATE);
        }
        if (Objects.equals(chatMessage.getMessageStatus(), 1)) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CHAT_MESSAGE_ALREADY_RECALLED);
        }
        // 超过三分钟的消息无法撤回
        long createTime = chatMessage.getCreateTime().getTime();
        long currentTimeMillis = System.currentTimeMillis();
        final int threeMinute = 180000;
        if (currentTimeMillis - createTime >= threeMinute) {
            return BaseResult.ofFail(BusinessCenterErrorCode.MESSAGES_SENT_MORE_THAN_THREE_MINUTES_AGO_CANNOT_BE_RECALLED);
        }
        int recalled = chatMessageMapper.recallMessage(messageId, user.getUserId());
        if (recalled == 0) {
            return BaseResult.ofFail(BusinessCenterErrorCode.CHAT_MESSAGE_ALREADY_RECALLED);
        }
        // 删除redis
        List<Long> userIds = chatMessageReceiptMapper.recipientUserIds(user.getTenantId(), user.getOrgId(),
                messageId, user.getUserId());
        if (CollUtil.isEmpty(userIds)) {
            userIds = group.getMembers().stream().map(BizChatMemberVo::getUserId)
                    .filter(id -> !Objects.equals(id, user.getUserId())).toList();
        }
        messageInfoService.deleteTemporary(userIds, group.getTenantId(), group.getOrgId(), messageId);
        return BaseResult.ofSuccess();
    }

    private record NotificationPlan(List<Long> toIds, Long billId, MessageKeyEnum messageKey) {
    }

}

