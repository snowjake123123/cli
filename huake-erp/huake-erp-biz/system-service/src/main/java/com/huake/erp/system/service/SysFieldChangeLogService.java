package com.huake.erp.system.service;

import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.context.TenantIgnoreContext;
import com.huake.erp.log.enums.FieldChangeActionType;
import com.huake.erp.log.enums.FieldChangeLogEntityEnum;
import com.huake.erp.log.event.FieldChangeLogProducer;
import com.huake.erp.log.translator.FieldValueTranslator;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.model.system.vo.req.FieldChangeLogQueryReqVo;
import com.huake.erp.model.system.vo.resp.FieldChangeLogTimelineRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.SysFieldChangeLogMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 字段变更日志表(SysFieldChangeLog)服务实现类
 * 提供字段变更日志的查询和保存功能
 *
 * @author xiaokang
 * @since 2026-01-13
 */
@Slf4j
@Service
public class SysFieldChangeLogService extends ServiceImpl<SysFieldChangeLogMapper, SysFieldChangeLog> {

    @Resource
    private FieldValueTranslator translator;

    @Resource
    private HttpServletRequest request;

    @Resource
    private FieldChangeLogProducer fieldChangeLogProducer;


    public List<SysFieldChangeLog> query(FieldChangeLogQueryReqVo reqVo) {
        // 否则查询全部
        List<SysFieldChangeLog> list;
        if (reqVo.getFieldKey() != null && !reqVo.getFieldKey().isEmpty()) {
            // 按字段查询
            list = queryByEntityAndField(reqVo.getEntityName(), reqVo.getEntityId(), reqVo.getFieldKey());
        } else {
            // 查询所有字段
            list = queryByEntity(reqVo.getEntityName(), reqVo.getEntityId());
        }
        return list;
    }

    /**
     * 保存单条字段变更日志
     *
     * @param changeLog 字段变更日志对象
     */
    public void saveChangeLog(SysFieldChangeLog changeLog) {
        // 字段变更日志由 MQ 异步消费落库，消费线程没有登录上下文，租户以消息体携带的 tenantId 为准，
        // 不能依赖租户拦截器回查 SecurityUtil.getUser()，否则会因凭证过期异常导致消费失败。
        boolean previousIgnore = TenantIgnoreContext.isIgnored();
        TenantIgnoreContext.setIgnore(true);
        try {
            baseMapper.insert(changeLog);
        } finally {
            TenantIgnoreContext.setIgnore(previousIgnore);
        }
    }

    /**
     * 根据业务对象查询字段变更日志列表（全部）
     *
     * @param entityName 业务对象名称
     * @param entityId   业务主键ID
     * @return 查询结果
     */
    public List<SysFieldChangeLog> queryByEntity(String entityName, Long entityId) {
        return baseMapper.selectByEntity(entityName, entityId);
    }

    /**
     * 根据业务对象和字段名查询变更历史
     *
     * @param entityName 业务对象名称
     * @param entityId   业务主键ID
     * @param fieldKey   字段名
     * @return 查询结果
     */
    public List<SysFieldChangeLog> queryByEntityAndField(String entityName, Long entityId,
                                                         String fieldKey) {
        return baseMapper.selectByEntityAndField(entityName, entityId, fieldKey);
    }

    /**
     * 查询字段变更日志时间线
     * 按年份分组，每个年份下按日期时间排序，同一批次的变更合并显示
     * 查询时根据当前用户的语言环境进行翻译
     *
     * @param entityName 业务对象名称
     * @param entityId   业务主键ID
     * @return 时间线数据
     */
    public FieldChangeLogTimelineRespVo queryTimeline(String entityName, Long entityId) {
        // 查询所有日志记录
        List<SysFieldChangeLog> logs = baseMapper.selectByEntity(entityName, entityId);
        splitEcommerceLineUpdateBatches(logs);

        // 按批次分组
        Map<String, List<SysFieldChangeLog>> batchMap = logs.stream()
                .collect(Collectors.groupingBy(
                        log -> log.getBatchId() != null ? log.getBatchId() : String.valueOf(log.getLogId()),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        // 构建时间线数据
        Map<String, List<FieldChangeLogTimelineRespVo.TimelineYearItem>> timeline = new LinkedHashMap<>();
        DateTimeFormatter yearFormatter = DateTimeFormatter.ofPattern("yyyy");
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("MM-dd");
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm");

        for (Map.Entry<String, List<SysFieldChangeLog>> entry : batchMap.entrySet()) {
            List<SysFieldChangeLog> batchLogs = entry.getValue();
            if (batchLogs.isEmpty()) {
                continue;
            }

            // 使用第一条记录的信息作为批次的基础信息
            SysFieldChangeLog firstLog = batchLogs.get(0);
            LocalDateTime createTime = firstLog.getCreateTime().toInstant()
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();

            if (createTime == null) {
                continue;
            }

            // 年份
            String year = createTime.format(yearFormatter);

            // 创建时间线项
            FieldChangeLogTimelineRespVo.TimelineYearItem item = new FieldChangeLogTimelineRespVo.TimelineYearItem();
            item.setDate(createTime.format(dateFormatter));
            item.setTime(createTime.format(timeFormatter));
            item.setBatchId(firstLog.getBatchId());
            item.setActionType(firstLog.getActionType());
            // 翻译行为标题
            item.setActionTitle(translateActionTitle(firstLog.getActionTitle(), firstLog.getActionTitleParams()));
            item.setOperatorId(firstLog.getOperatorId());
            item.setOperatorName(firstLog.getOperatorName());
            item.setDetailIdentifier(firstLog.getDetailIdentifier());
            item.setDetailIdentifierEnum(translateFieldLabel("", firstLog.getDetailIdentifierEnum()));

            // 构建变更详情列表并翻译
            List<FieldChangeLogTimelineRespVo.ChangeDetail> changes = new ArrayList<>();
            for (SysFieldChangeLog log : batchLogs) {
                FieldChangeLogTimelineRespVo.ChangeDetail detail = new FieldChangeLogTimelineRespVo.ChangeDetail();
                if (StringUtils.isBlank(log.getFieldKey())) {
                    continue;
                }
                // 新旧值都为空时，不显示具体信息
                if (StringUtils.isBlank(log.getOldValue()) && StringUtils.isBlank(log.getNewValue())) {
                    continue;
                }
                detail.setFieldKey(log.getFieldKey());
                // 翻译字段标签
                detail.setFieldLabel(translateFieldLabel(log.getFieldLabel(), log.getFieldLabelI18n()));
                detail.setFieldLabelI18n(log.getFieldLabelI18n());
                detail.setFieldType(log.getFieldType());
                detail.setOldValue(log.getOldValue());
                detail.setNewValue(log.getNewValue());
                // 翻译字段值
                String oldValueDisplay = translateFieldValue(log.getOldValue(), log.getFieldType(), log.getEnumType());
                String newValueDisplay = translateFieldValue(log.getNewValue(), log.getFieldType(), log.getEnumType());
                detail.setOldValueDisplay(oldValueDisplay);
                detail.setNewValueDisplay(newValueDisplay);
                detail.setChangeDescription(buildChangeDescription(detail.getFieldLabel(), oldValueDisplay, newValueDisplay));
                detail.setEnumType(log.getEnumType());

                changes.add(detail);
            }
            if (isEcommerceLineCreateOrDeleteLog(firstLog) && !changes.isEmpty()) {
                item.setDetailIdentifier(buildEcommerceLineSummary(firstLog, changes));
                item.setDetailIdentifierEnum(null);
                item.setChanges(new ArrayList<>());
            } else if (isNonChineseLocale() && isEcommerceOrderLog(firstLog) && !changes.isEmpty()) {
                item.setDetailIdentifier(changes.stream()
                        .map(FieldChangeLogTimelineRespVo.ChangeDetail::getChangeDescription)
                        .filter(StringUtils::isNotBlank)
                        .collect(Collectors.joining("\n")));
                item.setDetailIdentifierEnum(null);
                item.setChanges(new ArrayList<>());
            } else {
                item.setChanges(changes);
            }

            // 添加到对应年份的列表中
            timeline.computeIfAbsent(year, k -> new ArrayList<>()).add(item);
        }

        // 构建响应对象
        FieldChangeLogTimelineRespVo respVo = new FieldChangeLogTimelineRespVo();
        respVo.setTimeline(timeline);
        return respVo;
    }

    /**
     * 电商订单明细行修改日志按字段拆成独立时间轴，兼容已按同一批次写入的历史记录。
     */
    private void splitEcommerceLineUpdateBatches(List<SysFieldChangeLog> logs) {
        if (logs == null || logs.isEmpty()) {
            return;
        }
        for (SysFieldChangeLog log : logs) {
            if (!isEcommerceLineUpdateLog(log)) {
                continue;
            }
            String batchId = CharSequenceUtil.isNotBlank(log.getBatchId()) ? log.getBatchId() : String.valueOf(log.getLogId());
            log.setBatchId(batchId + "-" + log.getLogId());
        }
    }

    private boolean isEcommerceLineUpdateLog(SysFieldChangeLog log) {
        if (log == null || !StringUtils.equals(FieldChangeActionType.UPDATE.getCode(), log.getActionType())) {
            return false;
        }
        return isEcommerceLineLog(log);
    }

    /**
     * 电商订单明细行新增/删除按一行摘要展示，避免前端渲染成多条字段修改句式。
     */
    private boolean isEcommerceLineCreateOrDeleteLog(SysFieldChangeLog log) {
        if (log == null
                || (!StringUtils.equals(FieldChangeActionType.CREATE.getCode(), log.getActionType())
                && !StringUtils.equals(FieldChangeActionType.DELETE.getCode(), log.getActionType()))) {
            return false;
        }
        return isEcommerceLineLog(log);
    }

    private boolean isEcommerceLineLog(SysFieldChangeLog log) {
        if (log == null) {
            return false;
        }
        return StringUtils.equals(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), log.getEntityName())
                || StringUtils.equals(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT_SKU.getEntityName(), log.getEntityName())
                || StringUtils.equals(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_COST.getEntityName(), log.getEntityName());
    }

    private String buildEcommerceLineSummary(SysFieldChangeLog firstLog, List<FieldChangeLogTimelineRespVo.ChangeDetail> changes) {
        if (changes == null || changes.isEmpty()) {
            return "";
        }
        String delimiter = isNonChineseLocale() ? ", " : "，";
        return changes.stream()
                .map(detail -> buildEcommerceLineSummaryItem(firstLog, detail))
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(delimiter));
    }

    private String buildEcommerceLineSummaryItem(SysFieldChangeLog firstLog, FieldChangeLogTimelineRespVo.ChangeDetail detail) {
        if (detail == null || StringUtils.isBlank(detail.getFieldLabel())) {
            return "";
        }
        String value = StringUtils.equals(FieldChangeActionType.DELETE.getCode(), firstLog.getActionType())
                ? detail.getOldValueDisplay()
                : detail.getNewValueDisplay();
        if (StringUtils.isBlank(value)) {
            value = StringUtils.defaultIfBlank(detail.getNewValueDisplay(), detail.getOldValueDisplay());
        }
        if (StringUtils.isBlank(value)) {
            return "";
        }
        return detail.getFieldLabel() + "[" + value + "]";
    }

    private boolean isEcommerceOrderLog(SysFieldChangeLog log) {
        if (log == null) {
            return false;
        }
        String orderEntityName = FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_BASE.getEntityName();
        return StringUtils.equals(orderEntityName, log.getEntityName())
                || StringUtils.equals(orderEntityName, log.getMasterEntityName())
                || StringUtils.equals(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT.getEntityName(), log.getEntityName())
                || StringUtils.equals(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_PRODUCT_SKU.getEntityName(), log.getEntityName())
                || StringUtils.equals(FieldChangeLogEntityEnum.BIZ_ECOMMERCE_ORDER_COST.getEntityName(), log.getEntityName());
    }

    private boolean isNonChineseLocale() {
        String locale = getCurrentLocale();
        return StringUtils.isNotBlank(locale) && !StringUtils.startsWithIgnoreCase(locale, "zh");
    }

    /**
     * 获取当前用户的语言环境
     */
    private String getCurrentLocale() {
        if (request != null) {
            // 优先从请求头获取
            String language = request.getHeader("X-Language");
            if (CharSequenceUtil.isNotBlank(language)) {
                return language;
            }

            // 从 Accept-Language 获取
            Locale locale = request.getLocale();
            if (locale != null) {
                return locale.toString();
            }
        }

        // 默认中文
        return "zh_CN";
    }

    /**
     * 翻译行为标题
     * 支持国际化key和普通文本
     */
    private String translateActionTitle(String actionTitle, String params) {
        if (StringUtils.isBlank(actionTitle)) {
            return "";
        }

        // 如果是国际化key（以 action. 开头），进行翻译
        if (actionTitle.startsWith("action.")) {

            Object[] titleParams = null;
            if (StringUtils.isNotBlank(params)) {
                titleParams = actionTitle.endsWith("WithIdentifier") ? new Object[]{params} : params.split(",");
            }

            String translatedTitle = translator.translateFieldLabel(actionTitle, actionTitle, titleParams);
            if (StringUtils.equals(translatedTitle, actionTitle) && actionTitle.endsWith("WithIdentifier")) {
                String baseActionTitle = actionTitle.substring(0, actionTitle.indexOf("WithIdentifier"));
                return translator.translateFieldLabel(baseActionTitle, baseActionTitle, null);
            }
            return translatedTitle;
        }

        // 否则直接返回原文本（用户在注解中指定的文本）
        return actionTitle;
    }

    /**
     * 翻译字段标签
     */
    public String translateFieldLabel(String fieldLabel, String fieldLabelI18n) {
        return translator.translateFieldLabel(fieldLabel, fieldLabelI18n, null);
    }

    /**
     * 构建字段变更描述，供前端直接展示国际化后的句式。
     */
    private String buildChangeDescription(String fieldLabel, String oldValueDisplay, String newValueDisplay) {
        String newDisplay = StringUtils.defaultString(newValueDisplay);
        if (StringUtils.isNotBlank(oldValueDisplay)) {
            return translator.translateFieldLabel(
                    String.format("将「%s」从 \"[%s]\" 修改为 \"[%s]\"", fieldLabel, oldValueDisplay, newDisplay),
                    "fieldChangeLog.change.update",
                    new Object[]{fieldLabel, oldValueDisplay, newDisplay});
        }
        return translator.translateFieldLabel(
                String.format("将「%s」修改为 \"[%s]\"", fieldLabel, newDisplay),
                "fieldChangeLog.change.set",
                new Object[]{fieldLabel, newDisplay});
    }

    /**
     * 翻译字段值
     */
    private String translateFieldValue(String value, String fieldTypeName, String enumType) {
        if (value == null) {
            return null;
        }

        // 解析字段类型
        FieldType fieldType;
        try {
            fieldType = FieldType.valueOf(fieldTypeName);
        } catch (Exception e) {
            fieldType = FieldType.STRING;
        }

        return translator.translate(value, fieldType, enumType);
    }


    /**
     * 记录操作日志（操作型日志，不记录具体字段变更）
     *
     * @param user      当前用户信息
     * @param changeLog 字段变更日志对象（包含操作信息）
     */
    public void recordOperationLog(SimpleUserInfo user, SysFieldChangeLog changeLog) {
        if (changeLog == null) {
            log.error("字段变更日志对象为空");
            return;
        }
        try {
            // 生成批次ID
            String batchId = System.currentTimeMillis() + "-" + Thread.currentThread().getId();
            // 创建日志对象（操作型日志，不记录具体字段变更）
            changeLog.setBatchId(batchId);
            changeLog.setTraceId(MDC.get("traceId"));
            changeLog.setOperatorId(user.getUserId());
            changeLog.setOperatorName(user.getRealName());
            changeLog.setTenantId(user.getTenantId());
            changeLog.setCreateTime(new Date());

            // 发布日志
            List<SysFieldChangeLog> logs = new ArrayList<>();
            logs.add(changeLog);
            fieldChangeLogProducer.publishLogs(logs);
        } catch (Exception e) {
            log.error("手动记录操作日志失败: entityId={}, actionTitle={}", changeLog.getEntityId(), changeLog.getActionTitle(), e);
        }
    }

    /**
     * 记录同一操作批次下的多条字段变更日志
     *
     * @param user       当前用户信息
     * @param changeLogs 字段变更日志列表
     */
    public void recordOperationLogs(SimpleUserInfo user, List<SysFieldChangeLog> changeLogs) {
        if (changeLogs == null || changeLogs.isEmpty()) {
            return;
        }
        List<SysFieldChangeLog> effectiveChangeLogs = new ArrayList<>(changeLogs);
        effectiveChangeLogs.removeIf(changeLog -> changeLog == null);
        if (effectiveChangeLogs.isEmpty()) {
            return;
        }
        try {
            String batchId = System.currentTimeMillis() + "-" + Thread.currentThread().getId();
            Date now = new Date();
            for (SysFieldChangeLog changeLog : effectiveChangeLogs) {
                changeLog.setBatchId(batchId);
                changeLog.setTraceId(MDC.get("traceId"));
                changeLog.setOperatorId(user.getUserId());
                changeLog.setOperatorName(user.getRealName());
                changeLog.setTenantId(user.getTenantId());
                changeLog.setCreateTime(now);
            }
            fieldChangeLogProducer.publishLogs(effectiveChangeLogs);
        } catch (Exception e) {
            SysFieldChangeLog firstLog = effectiveChangeLogs.get(0);
            log.error("手动批量记录操作日志失败: entityId={}, actionTitle={}", firstLog.getEntityId(), firstLog.getActionTitle(), e);
        }
    }

    /**
     * 批量记录操作日志，但每条日志使用独立批次，时间轴按单条展示
     *
     * @param user       当前用户信息
     * @param changeLogs 字段变更日志列表
     */
    public void recordIndependentOperationLogs(SimpleUserInfo user, List<SysFieldChangeLog> changeLogs) {
        if (changeLogs == null || changeLogs.isEmpty()) {
            return;
        }
        List<SysFieldChangeLog> effectiveChangeLogs = new ArrayList<>(changeLogs);
        effectiveChangeLogs.removeIf(changeLog -> changeLog == null);
        if (effectiveChangeLogs.isEmpty()) {
            return;
        }
        try {
            Date now = new Date();
            for (SysFieldChangeLog changeLog : effectiveChangeLogs) {
                changeLog.setBatchId(UUID.randomUUID().toString());
                changeLog.setTraceId(MDC.get("traceId"));
                changeLog.setOperatorId(user.getUserId());
                changeLog.setOperatorName(user.getRealName());
                changeLog.setTenantId(user.getTenantId());
                changeLog.setCreateTime(now);
            }
            fieldChangeLogProducer.publishLogs(effectiveChangeLogs);
        } catch (Exception e) {
            SysFieldChangeLog firstLog = effectiveChangeLogs.get(0);
            log.error("手动独立批次记录操作日志失败: entityId={}, actionTitle={}", firstLog.getEntityId(), firstLog.getActionTitle(), e);
        }
    }

}
