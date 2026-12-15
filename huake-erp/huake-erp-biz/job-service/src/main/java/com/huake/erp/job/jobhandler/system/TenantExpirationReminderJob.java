package com.huake.erp.job.jobhandler.system;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.extra.mail.MailAccount;
import cn.hutool.extra.mail.MailUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.config.ExternalMailConfig;
import com.huake.erp.common.config.NotifyMailAccount;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.message.service.DelayedMessagePushService;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.model.SysTenant;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysTenantExpansion;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysTenantExpansionService;
import com.huake.erp.user.service.SysUserRoleService;
import com.huake.erp.user.service.SysUserService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import javax.mail.Transport;
import javax.mail.internet.MimeMessage;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 租户到期提醒定时任务
 *
 * @author erp
 * @since 2025-03-25
 */
@Slf4j
@Component
public class TenantExpirationReminderJob {

    @Resource
    private SysTenantExpansionService sysTenantExpansionService;

    @Resource
    private SysUserRoleService sysUserRoleService;

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysOrganizationService sysOrganizationService;

    @Resource
    private com.huake.erp.user.service.SysTenantService sysTenantService;

    @Resource
    private ExternalMailConfig emailConfig;

    @Resource
    private HuakePasswordEncoder passwordEncoder;

    @Resource
    private DelayedMessagePushService delayedMessagePushService;

    /**
     * 到期提醒天数：30天、15天、3天
     */
    private static final int[] REMINDER_DAYS = {30, 15, 3};

    /**
     * 租户到期提醒定时任务
     * 每天10点执行
     */
    @XxlJob("tenantExpirationReminderJob")
    public void tenantExpirationReminder() {
        XxlJobHelper.log("租户到期提醒定时任务开始：{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        log.info("=========== 租户到期提醒定时任务开始：{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));

        // 获取今天日期
        LocalDate today = LocalDate.now();

        for (int daysBefore : REMINDER_DAYS) {
            // 计算目标到期日期（今天 + daysBefore天）
            LocalDate targetExpirationDate = today.plusDays(daysBefore);
            Date targetDate = Date.from(targetExpirationDate.atStartOfDay(ZoneId.systemDefault()).toInstant());

            // 查询在该日期到期的租户
            List<SysTenantExpansion> tenantList = sysTenantExpansionService.getTenantsByExpirationDate(targetDate);

            if (CollUtil.isEmpty(tenantList)) {
                log.info("到期前{}天，没有需要提醒的租户", daysBefore);
                continue;
            }

            log.info("到期前{}天，共{}个租户需要提醒", daysBefore, tenantList.size());

            for (SysTenantExpansion tenant : tenantList) {
                try {
                    sendExpirationReminder(tenant, daysBefore);
                } catch (Exception e) {
                    log.error("发送租户到期提醒失败，tenantId={}，daysBefore={}", tenant.getTenantId(), daysBefore, e);
                }
            }
        }

        log.info("=========== 租户到期提醒定时任务结束：{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        XxlJobHelper.handleSuccess();
    }

    /**
     * 发送到期提醒
     *
     * @param tenant     租户信息
     * @param daysBefore 提前天数
     */
    private void sendExpirationReminder(SysTenantExpansion tenant, int daysBefore) {
        Long tenantId = tenant.getTenantId();
        Date expirationTime = tenant.getExpirationTime();

        // 获取租户下的总经理用户
        Set<Long> generalManagerIds = getGeneralManagerIds(tenantId);

        if (CollUtil.isEmpty(generalManagerIds)) {
            log.warn("租户{}下没有找到总经理用户", tenantId);
            return;
        }

        // 获取租户信息，获取orgNameDefault
        SysTenant sysTenant = sysTenantService.getById(tenantId);
        String orgNameDefault = sysTenant != null && StrUtil.isNotBlank(sysTenant.getOrgNameDefault())
                ? sysTenant.getOrgNameDefault() : "用户";

        // 格式化到期日期
        String expirationDateStr = DateUtil.format(expirationTime, DatePattern.NORM_DATE_PATTERN);

        // 1. 发送系统通知消息
        sendSystemMessage(tenantId, generalManagerIds, expirationDateStr, orgNameDefault);

        // 2. 发送邮件提醒
        sendEmailReminder(tenantId, generalManagerIds, expirationDateStr, daysBefore, orgNameDefault);

        log.info("已向租户{}的总经理用户发送到期提醒，到期日期：{}，提前天数：{}", tenantId, expirationDateStr, daysBefore);
    }

    /**
     * 发送系统通知消息
     *
     * @param tenantId          租户ID
     * @param generalManagerIds 总经理用户ID集合
     * @param expirationDateStr 到期日期字符串
     * @param orgNameDefault    租户默认组织名称
     */
    private void sendSystemMessage(Long tenantId, Set<Long> generalManagerIds, String expirationDateStr, String orgNameDefault) {
        // 获取租户下的组织列表
        List<SysOrganization> organizations = sysOrganizationService.getAllOrganizationByTenantIds(Lists.newArrayList(tenantId));
        if (CollUtil.isEmpty(organizations)) {
            log.warn("租户{}下没有可用组织，跳过消息发送", tenantId);
            return;
        }

        // 获取所有启用的组织ID
        List<Long> enabledOrgIds = organizations.stream()
                .filter(org -> org.getIsEnabled() != null && org.getIsEnabled().equals(EnableDisableEnum.ENABLE.getValue()))
                .map(SysOrganization::getOrgId)
                .collect(java.util.stream.Collectors.toList());

        if (CollUtil.isEmpty(enabledOrgIds)) {
            log.warn("租户{}下没有启用的组织，跳过消息发送", tenantId);
            return;
        }

        // 给每个启用的组织发送消息
        for (Long orgId : enabledOrgIds) {
            // 构建消息参数
            MessagePushParam messagePushParam = new MessagePushParam();
            messagePushParam.setToIds(generalManagerIds);
            messagePushParam.setTenantId(tenantId);
            messagePushParam.setOrgId(orgId);
            log.info("发送系统通知消息参数：{}", messagePushParam);

            // 消息模板参数
            MessageBodyParam bodyParam = new MessageBodyParam(new Object[]{expirationDateStr});
            messagePushParam.setBodyParam(bodyParam);

            // 立即发送消息
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.TENANT_EXPIRATION_REMINDER, messagePushParam);
        }
    }

    /**
     * 发送邮件提醒
     *
     * @param tenantId          租户ID
     * @param generalManagerIds 总经理用户ID集合
     * @param expirationDateStr 到期日期字符串
     * @param daysBefore        提前天数
     * @param orgNameDefault    租户默认组织名称
     */
    private void sendEmailReminder(Long tenantId, Set<Long> generalManagerIds, String expirationDateStr, int daysBefore, String orgNameDefault) {
        // 获取总经理用户的邮箱地址
        List<SysUser> generalManagers = sysUserService.listByIds(generalManagerIds);

        if (CollUtil.isEmpty(generalManagers)) {
            log.warn("租户{}下没有找到总经理用户信息", tenantId);
            return;
        }

        // 构建邮件账户
        MailAccount mailAccount = new NotifyMailAccount(emailConfig, passwordEncoder);

        // 使用Set去重，确保同一邮箱只发送一封邮件
        Set<String> sentEmails = new java.util.HashSet<>();

        // 给每个总经理发送邮件
        for (SysUser user : generalManagers) {
            String email = user.getUserEmail();
            if (StrUtil.isBlank(email)) {
                log.warn("用户{}没有配置工作邮箱，跳过邮件发送", user.getUserId());
                continue;
            }

            // 如果该邮箱已经发送过，跳过
            if (sentEmails.contains(email)) {
                log.info("邮箱{}已经发送过提醒邮件，跳过用户{}的邮件发送", email, user.getUserId());
                continue;
            }

            try {
                MimeMessage message = buildEmailMessage(mailAccount, email, expirationDateStr, daysBefore, orgNameDefault);
                Transport.send(message);
                sentEmails.add(email);
                log.info("已向用户{}({})发送到期提醒邮件", user.getUserId(), email);
            } catch (MessagingException e) {
                log.error("发送邮件失败，用户{}，邮箱{}", user.getUserId(), email, e);
            }
        }
    }

    /**
     * 构建邮件消息
     */
    private MimeMessage buildEmailMessage(MailAccount mailAccount, String toEmail, String expirationDateStr, int daysBefore, String orgNameDefault) throws MessagingException {
        MimeMessage message = new MimeMessage(MailUtil.getSession(mailAccount, false));
        MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
        helper.setFrom(emailConfig.getFrom());
        helper.setTo(toEmail);
        helper.setReplyTo(emailConfig.getReplayTo());
        helper.setSubject("【到期提醒】您的服务即将到期");

        String content = "<html><head><meta charset='UTF-8'></head><body>" +
                "<div style='font-family: Microsoft YaHei, Arial, sans-serif; padding: 20px;'>" +
                "    <h2 style='color: #333;'>久火ERP系统到期提醒</h2>" +
                "    <p style='font-size: 14px; line-height: 1.6; color: #666;'>" +
                "        尊敬的<span style='color: #0066cc;'>" + orgNameDefault + "</span>，您好！" +
                "    </p>" +
                "    <p style='font-size: 14px; line-height: 1.6; color: #666;'>" +
                "        您的服务期限将于<strong style='color: #ff6b6b;'>" + expirationDateStr + "</strong>到期（剩余" + daysBefore + "天）。" +
                "    </p>" +
                "    <p style='font-size: 14px; line-height: 1.6; color: #666;'>" +
                "        到期后系统将无法正常使用，为避免影响您的工作，请联系客服及时续费。" +
                "    </p>" +
                "    <p style='font-size: 14px; line-height: 1.6; color: #666;'>" +
                "        感谢您的支持！" +
                "    </p>" +
                "    <hr style='border: none; border-top: 1px solid #eee; margin: 20px 0;'>" +
                "    <p style='font-size: 12px; color: #999;'>" +
                "        此邮件由系统自动发送，请勿回复。" +
                "    </p>" +
                "</div>" +
                "</body></html>";

        helper.setText(content, true);
        return message;
    }

    /**
     * 转换邮件账户配置
     */
    /**
     * 获取租户下的总经理用户ID集合
     *
     * @param tenantId 租户ID
     * @return 总经理用户ID集合
     */
    private Set<Long> getGeneralManagerIds(Long tenantId) {
        // 查询租户下角色为总经理的用户
        return sysUserRoleService.getUserIdsByRoleType(tenantId, RoleTypeEnum.GENERAL_MANAGER.getRoleType());
    }
}
