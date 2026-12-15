package com.huake.erp.business.service.inq;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrFormatter;
import com.huake.erp.business.entity.BizChatGroup;
import com.huake.erp.business.entity.BizChatMessage;
import com.huake.erp.business.entity.inq.InqPurInquiryDutyRelation;
import com.huake.erp.business.entity.inq.InqPurInquirySheet;
import com.huake.erp.business.entity.inq.InqSaleInquiry;
import com.huake.erp.business.service.BizChatGroupService;
import com.huake.erp.business.service.BizChatMemberService;
import com.huake.erp.business.service.BizChatMessageService;
import com.huake.erp.business.vo.resp.BizChatMemberVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 询价单聊天群组以及消息推送、查询等服务
 *
 * @author kimi
 * @since 2026-01-15
 **/
@Service
@Slf4j
public class InqChatGroupMessageService {
    @Resource
    private BizChatGroupService bizChatGroupService;
    @Resource
    private BizChatMemberService bizChatMemberService;
    @Resource
    private InqSaleInquiryService inqSaleInquiryService;
    @Resource
    private InqInquiryMessageCountService inqInquiryMessageCountService;
    @Resource
    private InqInquiryPersonService inqInquiryPersonService;
    @Resource
    private InqPurInquiryDutyRelationService inqPurInquiryDutyRelationService;
    @Resource
    private BizChatMessageService bizChatMessageService;
    private static final String WHOLE_INQUIRY_CHAT_MESSAGE = "InqChatGroupMessageService.WHOLE_INQUIRY_CHAT_MESSAGE";
    private static final String PD_INQUIRY_CHAT_MESSAGE = "InqChatGroupMessageService.PD_INQUIRY_CHAT_MESSAGE";
    public static final String QUOTATION_CHAT_MESSAGE = "InqChatGroupMessageService.QUOTATION_CHAT_MESSAGE";
    public static final String PRODUCT_CHAT_MESSAGE = "InqChatGroupMessageService.PRODUCT_CHAT_MESSAGE";
    public static final String INQUIRY_PRODUCT_CHANGE_CHAT_MESSAGE = "InqChatGroupMessageService.INQUIRY_PRODUCT_CHANGE_CHAT_MESSAGE";
    @Resource
    private I18nConverter i18nConverter;

    public void sendPurInquiryChatMessage(InqPurInquirySheet sheet,
                                          SecurityUserInfo originalUser,
                                          List<SysUser> userList,
                                          String productName,
                                          int inquiryType) {

        try {
            BizChatGroup bizChatGroup = bizChatGroupService.checkChatGroupByBillId(sheet.getSourceOrderId(), false);
            BizChatMessage chatMessage = new BizChatMessage();
            chatMessage.setGroupId(bizChatGroup.getGroupId());
            Set<String> contentUserNames = new HashSet<>();
            Set<String> directMember = new HashSet<>();
            userList.forEach(i -> {
                if (Objects.equals(i.getUserId(), originalUser.getUserId())
                        || Objects.equals(i.getUserId(), sheet.getSaleInquirerId())) {
                    return;
                }
                if (CharSequenceUtil.isNotBlank(i.getRealName())) {
                    contentUserNames.add("@" + i.getRealName());
                }
                if (Objects.nonNull(i.getUserId())) {
                    directMember.add(i.getUserId().toString());
                }
            });
            if (CollUtil.isEmpty(contentUserNames)) {
                return;
            }
            String contentUserName = String.join(" ", contentUserNames);
            Locale locale = UserLocaleContextHolder.getLocale();
            if (inquiryType == 0) {
                chatMessage.setContent(StrFormatter.format(i18nConverter.convertConstant(WHOLE_INQUIRY_CHAT_MESSAGE, locale),
                        originalUser.getRealName(), contentUserName));
            } else {
                chatMessage.setContent(StrFormatter.format(i18nConverter.convertConstant(PD_INQUIRY_CHAT_MESSAGE, locale),
                        originalUser.getRealName(), productName, contentUserName));
            }
            chatMessage.setDirectMember(String.join(",", directMember));
            bizChatMessageService.addMessage(sheet.getSourceOrderId(), chatMessage);
        } catch (Exception e) {
            log.error("询价单聊天群组推送异常", e);
        }
    }

    public void sendSaleInquiryChatMessage(InqPurInquirySheet sheet,
                                           SecurityUserInfo originalUser,
                                           String productName,
                                           String msgTemplate) {
        if (Objects.equals(sheet.getSaleInquirerId(), originalUser.getUserId())) {
            return;
        }
        // TODO: 2026/1/16 上线之前放开注释，消息推送问题不可影响单据流转
        try {
            BizChatGroup bizChatGroup = bizChatGroupService.checkChatGroupByBillId(sheet.getSourceOrderId(), false);
            BizChatMessage chatMessage = new BizChatMessage();
            chatMessage.setGroupId(bizChatGroup.getGroupId());
            Set<String> contentUserNames = new HashSet<>();
            Set<String> directMember = new HashSet<>();
            if (CharSequenceUtil.isNotBlank(sheet.getSaleInquirerName())) {
                contentUserNames.add("@" + sheet.getSaleInquirerName());
            }
            if (Objects.nonNull(sheet.getSaleInquirerId())) {
                directMember.add(sheet.getSaleInquirerId().toString());
            }
            if (CollUtil.isEmpty(contentUserNames)) {
                return;
            }
            String contentUserName = String.join(" ", contentUserNames);
            Locale locale = UserLocaleContextHolder.getLocale();
            chatMessage.setContent(StrFormatter.format(i18nConverter.convertConstant(msgTemplate, locale),
                    contentUserName, productName));
            chatMessage.setDirectMember(String.join(",", directMember));
            bizChatMessageService.addMessage(sheet.getSourceOrderId(), chatMessage);
        } catch (Exception e) {
            log.error("询价单聊天群组推送异常", e);
        }
    }

    /**
     * 发送销售询价单聊天群组推送
     *
     * @param sheet          询价单
     * @param originalUser   操作人
     * @param userList       推送用户
     * @param params         参数
     * @param messageI18nKey 消息i18nKey
     */
    public void sendSaleInquiryChatMessage(InqPurInquirySheet sheet,
                                           SecurityUserInfo originalUser,
                                           List<SysUser> userList,
                                           String messageI18nKey, String... params) {
        try {
            BizChatGroup bizChatGroup = bizChatGroupService.checkChatGroupByBillId(sheet.getSourceOrderId(), false);
            BizChatMessage chatMessage = new BizChatMessage();
            chatMessage.setGroupId(bizChatGroup.getGroupId());
            Set<String> contentUserNames = new HashSet<>();
            Set<String> directMember = new HashSet<>();
            userList.forEach(i -> {
                if (Objects.equals(i.getUserId(), originalUser.getUserId())
                        || Objects.equals(i.getUserId(), sheet.getSaleInquirerId())) {
                    return;
                }
                if (CharSequenceUtil.isNotBlank(i.getRealName())) {
                    contentUserNames.add("@" + i.getRealName());
                }
                if (Objects.nonNull(i.getUserId())) {
                    directMember.add(i.getUserId().toString());
                }
            });
            if (Objects.nonNull(sheet.getSaleInquirerId())) {
                directMember.add(sheet.getSaleInquirerId().toString());
            }
            if (CollUtil.isEmpty(contentUserNames)) {
                return;
            }
            String contentUserName = String.join(" ", contentUserNames);
            Locale locale = UserLocaleContextHolder.getLocale();
            // 合并 contentUserName 和 params 为完整的参数数组
            Object[] allParams = new Object[params.length + 1];
            allParams[0] = contentUserName;
            for (int i = 0; i < params.length; i++) {
                allParams[i + 1] = params[i] == null ? "" : params[i];
            }
            chatMessage.setContent(StrFormatter.format(i18nConverter.convertConstant(messageI18nKey, locale), allParams));
            chatMessage.setDirectMember(String.join(",", directMember));
            bizChatMessageService.addMessage(sheet.getSourceOrderId(), chatMessage);
        } catch (Exception e) {
            log.error("询价单聊天群组推送异常", e);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeGroupMembers(Long saleInquiryId) {
        Set<Long> newMembers = CollUtil.newHashSet();
        InqSaleInquiry saleInquiry = inqSaleInquiryService.getById(saleInquiryId);
        newMembers.add(saleInquiry.getPreparedBy());
        Long purInquiryId = saleInquiry.getPurInquiryId();
        List<SysUser> participantList = inqInquiryPersonService.getParticipantList(saleInquiryId, purInquiryId);
        if (CollUtil.isNotEmpty(participantList)) {
            participantList.forEach(participant -> newMembers.add(participant.getUserId()));
        }
        List<InqPurInquiryDutyRelation> dutyRelations = inqPurInquiryDutyRelationService.responsibleListByPurInquiryId(purInquiryId, false);
        if (CollUtil.isNotEmpty(dutyRelations)) {
            dutyRelations.forEach(dutyRelation -> newMembers.add(dutyRelation.getUserId()));
        }
        BizChatGroup bizChatGroup = bizChatGroupService.selectChatGroupByBillId(saleInquiryId);
        if (Objects.isNull(bizChatGroup)) {
            return;
        }
        BaseResult<List<BizChatMemberVo>> result = bizChatMemberService.getIncludedSelfMembers(bizChatGroup.getGroupId());
        List<BizChatMemberVo> memberVos = result.getData();
        Set<Long> oldMembers = memberVos.stream().map(BizChatMemberVo::getUserId).collect(Collectors.toSet());
        Set<Long> deleteMembers = new HashSet<>(CollUtil.subtract(oldMembers, newMembers));
        Set<Long> addMembers = new HashSet<>(CollUtil.subtract(newMembers, oldMembers));
        bizChatGroupService.changeGroupMembers(saleInquiryId, addMembers, deleteMembers);
    }

    @Transactional(rollbackFor = Exception.class)
    public void initChatGroup(InqSaleInquiry saleInquiry, List<Long> personIds) {
        HashSet<Long> groupMembers = new HashSet<>();
        groupMembers.add(saleInquiry.getPreparedBy());
        groupMembers.addAll(personIds);
        BizChatGroup chatGroup = new BizChatGroup();
        chatGroup.setBillId(saleInquiry.getInquiryId());
        chatGroup.setBillType(BizSourceBillTypeEnum.INQ_SALE_INQUIRY.getValue());
        chatGroup.setCustomerId(saleInquiry.getCustomerId());
        BaseResult<BizChatGroup> chatGroupBaseResult = bizChatGroupService.init(chatGroup, groupMembers);
        if (chatGroupBaseResult.isSuccess()) {
            BizChatGroup bizChatGroup = chatGroupBaseResult.getData();
            saleInquiry.setChatGroupId(bizChatGroup.getGroupId());
        }
    }


    public void pushPopMsg(BizSourceBillTypeEnum billTypeEnum,
                           Set<Long> userIds,
                           MessageKeyEnum messageKeyEnum,
                           String sheetCode,
                           Long inquiryId,
                           Long createBy,
                           SecurityUserInfo originalUser) {
        try {
            if (CollUtil.isEmpty(userIds)) {
                return;
            }
            Object[] contentParams = {sheetCode};
            MessageBodyParam bodyParam = new MessageBodyParam(contentParams);
            MessagePushParam pushParam = new MessagePushParam(new HashSet<>(userIds));
            pushParam.setBodyParam(bodyParam);
            pushParam.setMessageJumpParamVos(pushParam.addMessageJump(inquiryId,
                    billTypeEnum, sheetCode, createBy));
            MessagePushUtil.syncPushMessage(messageKeyEnum, pushParam);
            inqInquiryMessageCountService.addUnreadMessage(inquiryId, userIds, originalUser);
        } catch (Exception e) {
            log.error("询价单弹窗消息推送异常", e);
        }
    }

    public void pushPurMessage(InqPurInquirySheet sheet,
                               BizSourceBillTypeEnum billTypeEnum,
                               Set<Long> userIds,
                               MessageKeyEnum messageKeyEnum, SecurityUserInfo originalUser) {
        pushPopMsg(billTypeEnum, userIds, messageKeyEnum, sheet.getSheetCode(), sheet.getInquiryId(), sheet.getCreateBy(), originalUser);
    }


}
