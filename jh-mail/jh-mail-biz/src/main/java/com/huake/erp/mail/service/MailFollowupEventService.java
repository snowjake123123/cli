package com.huake.erp.mail.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.util.HuakeSecurityContextHolder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.transaction.service.OutboxService;
import com.huake.erp.mail.api.checker.MailIdUtil;
import com.huake.erp.mail.api.vo.MailVo;
import com.huake.erp.mail.dao.MailFollowupMapper;
import com.huake.erp.mail.entity.MailInfo;
import com.huake.erp.mail.enums.MailDispenseTypeEnum;
import com.huake.erp.mail.api.enums.MailFolderBoxEnum;
import com.huake.erp.mail.enums.MailSendStatusEnum;
import com.huake.erp.mail.vo.send.MailSendContentVo;
import com.huake.erp.model.system.vo.mail.MailFollowedVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.api.message.SystemMessage;
import com.huake.erp.system.api.vo.MailFollowupActionReqVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import java.util.stream.Collectors;

/**
 * 在邮件业务事务内登记成功事实，提交后由 Outbox 可靠投递 CRM 通知。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MailFollowupEventService {

    private final OutboxService outboxService;
    private final MailFollowupMapper mapper;

    /**
     * 原邮件永久删除与其派生来源一同失效，不恢复已经处理过的旧提醒。
     *
     * @param mailIds 永久删除的原邮件主键
     */
    @Transactional(rollbackFor = Exception.class)
    public void originDeleted(List<Long> mailIds) {
        List<MailVo> sources = new ArrayList<>(mapper.selectDerivedSources(mailIds, SecurityUtil.getSimpleUser().getOrgId()));
        sources.addAll(mailIds.stream().map(id -> MailVo.builder().mailId(id)
                .dispenseType(MailDispenseTypeEnum.ORIGIN.getKey()).build()).toList());
        invalidated(sources);
    }

    /**
     * 自动回复标记只更新邮件状态，不能以执行当天另造一条标处理成功事实。
     *
     * @param mailId 原邮件主键
     * @param orgId 原组织
     * @param tenantId 原租户
     */
    @Transactional(rollbackFor = Exception.class)
    public void markReplied(Long mailId, Long orgId, Long tenantId) {
        mapper.markForwardedOrigin(mailId, MailDispenseTypeEnum.ORIGIN.getKey(), orgId, tenantId);
    }

    /**
     * 与发送成功状态同事务登记单封通知，群发聚合行不能替代逐收件人成功结果。
     *
     * @param mail 本事务已保存成功状态的邮件，包含原操作者上下文及实际成功收件人
     */
    @Transactional(rollbackFor = Exception.class)
    public void sent(MailInfo mail) {
        if (!MailSendStatusEnum.SUCCESS.getKey().equals(mail.getSendStatus())
                || Boolean.TRUE.equals(mail.getMassSendSingleShow()) || CharSequenceUtil.isBlank(mail.getCrmFollowupContext())) {
            return;
        }
        MailFollowupActionReqVo request = JSON.parseObject(mail.getCrmFollowupContext(), MailFollowupActionReqVo.class);
        if (request.getUserId() == null || mail.getSendDate() == null) {
            throw new MailFollowupOutboxException("发信成功事实缺少原操作者或成功时间");
        }
        // 1. 同事务领取通知标志，重复保存成功结果时不重复登记；后续失败随事务回滚。
        if (mapper.markNotified(mail.getMailId(), request.getOrgId(), request.getTenantId()) == 0) {
            return;
        }
        Set<String> addresses;
        if (request.getOriginMailId() != null) {
            addresses = request.getMailFollowedVos().stream().map(MailFollowedVo::getMail)
                    .collect(Collectors.toSet());
        } else {
            MailSendContentVo content = MailSendContentVo.convertSendContent(mail);
            addresses = Stream.of(content.getTos(), content.getCcs(), content.getBccs()).filter(Objects::nonNull)
                    .flatMap(Set::stream).collect(Collectors.toSet());
        }
        request.setActionType(3);
        request.setSourceVersion(1L);
        request.setEffectiveAt(mail.getSendDate());
        request.setMailFollowedVos(sources(mail, addresses));
        // 2. 与成功状态一起保存 Outbox，MQ 投递等待当前事务提交。
        if (!request.getMailFollowedVos().isEmpty()) {
            publish(request);
        }
        if (request.getActionType() == 3 && request.getOriginMailId() != null) {
            mapper.markForwardedOrigin(request.getOriginMailId(), request.getOriginDispenseType(), request.getOrgId(), request.getTenantId());
        }
    }

    /**
     * 已处理以该次业务成功时间和所选来源登记，重复标为已处理不产生新动作。
     *
     * @param mails 操作前的所选邮件快照
     * @param successAt 本次处理成功时间
     */
    @Transactional(rollbackFor = Exception.class)
    public void processed(List<MailInfo> mails, Date successAt) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        MailFollowupActionReqVo request = context(user, 4, successAt);
        request.setSourceVersion(successAt.getTime());
        List<MailFollowedVo> sources = new ArrayList<>();
        for (MailInfo mail : mails) {
            if (!Boolean.TRUE.equals(mail.getIsDeal())) {
                String address = CharSequenceUtil.blankToDefault(mail.getReplayTo(), mail.getFromAddress());
                if (CharSequenceUtil.isNotBlank(address)) {
                    sources.addAll(sources(mail, Set.of(address)));
                }
            }
        }
        if (!sources.isEmpty()) {
            request.setMailFollowedVos(sources);
            publish(request);
        }
    }

    /**
     * 删除、移入回收站后的来源失效通知，迟到收信不能重建旧提醒。
     *
     * @param mails 失效的邮件来源
     */
    @Transactional(rollbackFor = Exception.class)
    public void invalidated(List<MailVo> mails) {
        if (mails.isEmpty()) {
            return;
        }
        MailFollowupActionReqVo request = context(SecurityUtil.getSimpleUser(), 0, new Date());
        request.setMailFollowedVos(mails.stream().map(mail -> {
            MailFollowedVo source = new MailFollowedVo();
            source.setMailId(mail.getMailId());
            source.setDispenseType(mail.getDispenseType());
            return source;
        }).toList());
        publish(request);
    }

    /**
     * 提取标准邮箱，来源身份始终取业务邮件主键。
     */
    private List<MailFollowedVo> sources(MailInfo mail, Set<String> addresses) {
        return MailIdUtil.handleContactAddress(new ArrayList<>(addresses)).stream().map(address -> {
            MailFollowedVo source = new MailFollowedVo();
            source.setMailId(mail.getMailId());
            source.setDispenseType(Objects.requireNonNullElse(mail.getDispenseType(), MailDispenseTypeEnum.ORIGIN.getKey()));
            source.setMail(address);
            source.setSubject(mail.getSubject());
            source.setMailFrom(mail.getFromAddress());
            source.setMailTo(mail.getReceiveAddress());
            source.setType(MailFolderBoxEnum.SEND.getKey());
            return source;
        }).toList();
    }

    /**
     * 创建原操作人员上下文。
     */
    private MailFollowupActionReqVo context(SimpleUserInfo user, Integer actionType, Date successAt) {
        MailFollowupActionReqVo request = new MailFollowupActionReqVo();
        request.setOrgId(user.getOrgId());
        request.setTenantId(user.getTenantId());
        request.setUserId(user.getUserId());
        request.setActionType(actionType);
        request.setEffectiveAt(successAt);
        return request;
    }

    /**
     * 在原业务事务内保存 Outbox，异步发送沿用冻结的原操作者。
     */
    private void publish(MailFollowupActionReqVo request) {
        SecurityUserInfo previous = HuakeSecurityContextHolder.getContext();
        HuakeSecurityContextHolder.setContext(SecurityUserInfo.build(request.getTenantId(), request.getOrgId(), request.getUserId()));
        try {
            if (!outboxService.sendMessage(request, SystemMessage.handlerMailFollowupAction()).isSuccess()) {
                throw new MailFollowupOutboxException("保存邮件跟进成功事实失败");
            }
        } finally {
            if (previous == null) {
                HuakeSecurityContextHolder.clearContext();
            } else {
                HuakeSecurityContextHolder.setContext(previous);
            }
        }
    }
}
