package com.huake.erp.job.jobhandler.system;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.extra.mail.MailAccount;
import cn.hutool.extra.mail.MailUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.config.ExternalMailConfig;
import com.huake.erp.common.config.NotifyMailAccount;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.common.tools.util.DatabaseInfoUtil;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.EnableDisableEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.enums.RedisDataKeyEnum;
import com.huake.erp.model.base.model.SysTenant;
import com.huake.erp.model.base.vo.TableCapacity;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.entity.SysTenantExpansion;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.enums.CapacityUnitEnum;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysTenantExpansionService;
import com.huake.erp.user.service.SysTenantService;
import com.huake.erp.user.service.SysUserQueryService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.mail.MessagingException;
import javax.mail.Transport;
import javax.mail.internet.MimeMessage;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 租户容量统计定时任务
 *
 * @author lwk
 * @since 2025-09-12
 */
@Slf4j
@Component
public class SysTenantStatisticsCapacityJob {
    @Resource
    private SysTenantExpansionService tenantExpansionService;
    @Resource
    private SysTenantService sysTenantService;
    @Resource
    private DatabaseInfoUtil databaseInfoUtil;
    @Resource
    private ExternalMailConfig emailConfig;
    @Resource
    private HuakePasswordEncoder passwordEncoder;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysOrganizationService sysOrganizationService;

    /**
     * 日程信息 定时任务
     */
    @XxlJob("sysTenantStatisticsCapacityHandler")
    public void sysTenantStatisticsCapacityHandler() {
        XxlJobHelper.log("定时任务start【租户容量统计定时任务】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_PATTERN));
        log.info("=========== 定时任务start 【租户容量统计定时任务】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_FORMATTER));
        try {
            handleTenantCapacity();
        } catch (SQLException e) {
            log.error("定时任务【租户容量统计定时任务】失败，失败原因：{}", e.getMessage());
            XxlJobHelper.handleFail();
            throw new RuntimeException(e);
        }
        log.info("=========== 定时任务end 【租户容量统计定时任务】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_FORMATTER));
        XxlJobHelper.log("定时任务end【租户容量统计定时任务】{}", DateUtil.format(new Date(), DatePattern.NORM_DATETIME_MS_FORMAT));
        XxlJobHelper.handleSuccess();
    }

    public void handleTenantCapacity() throws SQLException {
        List<SysTenant> allTenant = sysTenantService.getAllNormalTenant();
        if (CollUtil.isEmpty(allTenant)) {
            log.info("没有正常启用的租户，无需统计租户容量");
            return;
        }
        // 1.获取当前的数据库名
        String databaseName = databaseInfoUtil.getDatabaseName();
        // 2.获取所有存在租户id的表
        List<String> tableNames = tenantExpansionService.getTableNamesHasTenantId(databaseName);
        // 3.获取每个表的的容量信息
        List<TableCapacity> tableCapacityList = tenantExpansionService.getTableCapacity(databaseName, tableNames);
        Map<String, TableCapacity> tableNameToCapacityMap = tableCapacityList.stream()
                .filter(c -> Objects.nonNull(c) && c.getTableSize().compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toMap(TableCapacity::getTableName, Function.identity(), (k1, k2) -> k1));
        if (CollUtil.isEmpty(tableNameToCapacityMap)) {
            log.info("所有表都没有数据");
        }
        // 4.初始化租户容量映射
        Map<Long, SysTenant> tenantMap = allTenant.stream().collect(Collectors.toMap(SysTenant::getTenantId, Function.identity(), (k1, k2) -> k1));
        List<Long> allTenantId = allTenant.stream().map(SysTenant::getTenantId).collect(Collectors.toList());
        Map<Long, BigDecimal> dbCapacityMap = allTenant.stream().collect(Collectors.toMap(SysTenant::getTenantId, k -> BigDecimal.ZERO, (k1, k2) -> k1));
        // 批量获取所有表的租户行数
        Map<String, List<Map<String, Object>>> tableToRowsMap = new HashMap<>();
        for (String tableName : tableNames) {
            if (tableNameToCapacityMap.containsKey(tableName)) {
                List<Map<String, Object>> singleTableRows = tenantExpansionService.getSingleTableRows(tableName);
                if (CollUtil.isNotEmpty(singleTableRows)) {
                    tableToRowsMap.put(tableName, singleTableRows);
                }
            }
        }
        // 5.计算每个租户在每个表中的容量并累加
        tableToRowsMap.entrySet().parallelStream().forEach(entry -> {
            String tableName = entry.getKey();
            List<Map<String, Object>> singleTableRows = entry.getValue();
            TableCapacity tableCapacity = tableNameToCapacityMap.get(tableName);
            BigDecimal tableTotalCapacity = tableCapacity.getTableSize();
            Map<Long, Long> tenantToRowCountMap = singleTableRows.stream()
                    .collect(Collectors.toMap(s -> (Long) s.get("tenantId"), s -> (Long) s.get("rowCount")));
            long tableTotalRows = tenantToRowCountMap.values().stream().mapToLong(Long::longValue).sum();
            // 计算每个租户在当前表中的容量并累加到总容量
            for (Long tenantId : allTenantId) {
                Long rowCount = tenantToRowCountMap.get(tenantId);
                if (Objects.nonNull(rowCount) && rowCount > 0) {
                    BigDecimal tenantTableCapacity = tableTotalCapacity
                            .multiply(BigDecimal.valueOf(rowCount))
                            .divide(BigDecimal.valueOf(tableTotalRows), 2, RoundingMode.HALF_UP);
                    dbCapacityMap.merge(tenantId, tenantTableCapacity, BigDecimal::add);
                }
            }
        });
        // 6.统计所有租户的文件容量
        List<Map<String, Object>> fileCapacitys = tenantExpansionService.staticsFileSize();
        if (CollUtil.isEmpty(fileCapacitys)) {
            log.info("没有文件数据");
        }
        Map<Long, BigDecimal> fileCapacityMap = fileCapacitys.stream()
                .filter(c -> Objects.nonNull(c) && Objects.nonNull(c.get("fileSize")) && ((BigDecimal) c.get("fileSize")).compareTo(BigDecimal.ZERO) > 0)
                .collect(Collectors.toMap(c -> (Long) c.get("tenantId"), c -> (BigDecimal) c.get("fileSize")));
        // 7.查询所有租户的文件容量
        List<SysTenantExpansion> tenantInitCapacityList = tenantExpansionService.getTenantInitCapacityList();
        Map<Long, BigDecimal> tenantInitCapacityMap = new HashMap<>();
        if (CollUtil.isNotEmpty(tenantInitCapacityList)) {
            tenantInitCapacityMap = tenantInitCapacityList.stream()
                    .collect(Collectors.toMap(SysTenantExpansion::getTenantId, SysTenantExpansion::getInitialCapacityGb, (k1, k2) -> k1));
        }
        // 8.组装更租户的数据库存储使用量
        List<SysTenantExpansion> updateTenantExpansionList = new ArrayList<>();
        Map<Long, Boolean> tenantCapacityMap = new HashMap<>();
        List<Long> overCapacityTenantIds = new ArrayList<>();
        Map<SysTenant, SysTenantExpansion> tenantIsOverCapacityWarningMap = new HashMap<>();
        for (Long tenantId : allTenantId) {
            BigDecimal dbCapacityMb = dbCapacityMap.getOrDefault(tenantId, BigDecimal.ZERO);
            BigDecimal fileCapacityMb = fileCapacityMap.getOrDefault(tenantId, BigDecimal.ZERO);
            BigDecimal totalCapacityMb = dbCapacityMb.add(fileCapacityMb);
            // 获取租户实体
            SysTenantExpansion tenantExpansion = new SysTenantExpansion();
            tenantExpansion.setTenantId(tenantId);
            // 更新数据库存储使用量
            tenantExpansion.setDbCapacityMb(dbCapacityMb);
            tenantExpansion.setFileCapacityMb(fileCapacityMb);
            tenantExpansion.setUsedCapacityMb(totalCapacityMb);
            // 判断是否超限
            if (tenantInitCapacityMap.containsKey(tenantId)) {
                BigDecimal initCapacityGB = tenantInitCapacityMap.get(tenantId);
                BigDecimal initCapacityMb = initCapacityGB.multiply(new BigDecimal(1024));
                if (totalCapacityMb.compareTo(initCapacityMb) >= 0) {
                    tenantCapacityMap.put(tenantId, true);
                    overCapacityTenantIds.add(tenantId);
                } else {
                    tenantCapacityMap.put(tenantId, false);
                }
                if (totalCapacityMb.compareTo(initCapacityMb.multiply(new BigDecimal("0.85"))) >= 0) {
                    SysTenantExpansion isOverCapacityTenantExpansion = new SysTenantExpansion();
                    isOverCapacityTenantExpansion.setUsedCapacityMb(totalCapacityMb);
                    isOverCapacityTenantExpansion.setInitialCapacityGb(initCapacityGB);
                    tenantIsOverCapacityWarningMap.put(tenantMap.get(tenantId), isOverCapacityTenantExpansion);
                }
            }
            log.info("组装租户 {} 的数据库存储使用量: {} 字节", tenantId, tenantExpansion);
            updateTenantExpansionList.add(tenantExpansion);
        }
        // 9.分批去更新
        List<List<SysTenantExpansion>> partition = ListUtil.partition(updateTenantExpansionList, NumberConstants.ONE_HUNDRED);
        for (List<SysTenantExpansion> partTenants : partition) {
            tenantExpansionService.batchUpdateUsedCapacity(partTenants);
        }
        // 10.存入redis中
        for (Map.Entry<Long, Boolean> entry : tenantCapacityMap.entrySet()) {
            Long tenantId = entry.getKey();
            String key = RedisDataKeyEnum.TENANT_CAPACITY_IS_OVER.getKeyTemp() + ":" + tenantId;
            RedisUtil.strSet(key, entry.getValue());
        }
        // 11.发送提醒邮件
        if (CollUtil.isNotEmpty(tenantIsOverCapacityWarningMap)) {
            sendWarningEmail(tenantIsOverCapacityWarningMap);
        }
        sendTenantCapacityMessage(overCapacityTenantIds);
    }

    /**
     * 发送提醒邮件
     *
     * @param tenantMap
     */
    public void sendWarningEmail(Map<SysTenant, SysTenantExpansion> tenantMap) {
        try {
            MailAccount mailAccount = new NotifyMailAccount(emailConfig, passwordEncoder);
            for (Map.Entry<SysTenant, SysTenantExpansion> entry : tenantMap.entrySet()) {
                MimeMessage message = buildMsg(entry.getKey(), entry.getValue(), mailAccount);
                Transport.send(message);
            }
        } catch (MessagingException ex) {
            log.error("发送邮件失败，异常信息：{}", ex.getMessage());
        }
    }

    /**
     * todo 去邮件服务发送邮件
     */
    private MimeMessage buildMsg(SysTenant tenant, SysTenantExpansion tenantExpansion, MailAccount mailAccount) throws MessagingException {
        MimeMessage message = new MimeMessage(MailUtil.getSession(mailAccount, false));
        MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
        //这里可以自定义发信名称
        helper.setFrom(emailConfig.getFrom());
        helper.setTo(tenant.getTenantMail());
        helper.setReplyTo(emailConfig.getReplayTo());
        helper.setSubject("租户资源容量预警通知");
        String content = "<html><head><meta charset='UTF-8'></head><body>" +
                "<p>尊敬的租户管理员:</p>" +
                "<p>您好！</p>" +
                "<p>系统监测到您所管理的租户资源已用容量超出 85% 预警线，具体数据如下：</p>" +
                "<ul>" +
                "<li>当前已用容量：" + CapacityUnitEnum.formatStorage(tenantExpansion.getUsedCapacityMb(), "MB") + "</li>" +
                "<li>资源容量上限：" + CapacityUnitEnum.formatStorage(tenantExpansion.getInitialCapacityGb(), "GB") + "</li>" +
                "</ul>" +
                "<p>为保障您的业务持续稳定运行，避免因容量不足导致服务中断或受限，请尽快处理容量问题。</p>" +
                "<h3>若需扩容，可通过以下方式联系技术支持：</h3>" +
                "<ul>" +
                "<li>联系电话：400-026-02606</li>" +
                "<li>联系邮箱：service@jiufire.com</li>" +
                "</ul>" +
                "<p><span style=\"font-weight: bold;\"><b>重要提示：</b></span>若容量持续升高至上限，系统将可能触发业务限制（如禁止数据写入），" +
                "届时会对您的正常业务造成影响，请务必及时处理！</p>" +
                "<p>感谢您的理解与配合！</p>" +
                "<p>久火ERP</p>" +
                "<p>" + DateUtil.now() + "</p>" +
                "</body></html>";
        helper.setText(content, true);
        return message;
    }

    /**
     * 超限后发送消息给总经理
     *
     * @param tenantIds 超限的租户id列表
     */
    public void sendTenantCapacityMessage(List<Long> tenantIds) {
        if (CollUtil.isEmpty(tenantIds)) {
            return;
        }
        List<SysOrganization> organizations = sysOrganizationService.getAllOrganizationByTenantIds(tenantIds);
        if (CollUtil.isEmpty(organizations)) {
            return;
        }
        Map<Long, Long> orgIdToTenantId = organizations.stream().filter(sysOrganization -> sysOrganization.getIsEnabled().equals(EnableDisableEnum.ENABLE.getValue()))
                .collect(Collectors.toMap(SysOrganization::getOrgId, SysOrganization::getTenantId));
        for (Map.Entry<Long, Long> entry : orgIdToTenantId.entrySet()) {
            Long orgId = entry.getKey();
            Long tenantId = entry.getValue();
            SysUser generalManager = sysUserQueryService.selectOrgGeneralManager(orgId);
            if (generalManager == null) {
                continue;
            }
            List<Long> toIds = Lists.newArrayList(generalManager.getUserId());
            Object[] contentParams = {};
            MessagePushParam pushParam = new MessagePushParam(toIds, tenantId, orgId);
            pushParam.setBodyParam(new MessageBodyParam(contentParams));
            MessagePushUtil.asyncPushMessage(MessageKeyEnum.TENANT_OVER_CAPACITY_MSG, pushParam);
        }
    }
}
