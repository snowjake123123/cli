package com.huake.erp.system.service;

import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.dao.SysParamSettingMapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 提供待跟进查询和定时释放共用的组织参数及北京时间窗口。
 *
 * @author 杨海生
 * @since 2026-11-25
 */
@Service
@Slf4j
public class CrmFollowupSettingsService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final List<SysParamKeyEnum> RULES = List.of(
            SysParamKeyEnum.CRM_FILING_OF_NEW_CUSTOMERS,
            SysParamKeyEnum.CRM_NOT_CONCLUDED_AND_NOT_FOLLOWED_UP,
            SysParamKeyEnum.CRM_NO_TRANSACTION_AND_NO_ORDER,
            SysParamKeyEnum.CRM_TRANSACTION_NOT_FOLLOWED_UP,
            SysParamKeyEnum.CRM_NO_NEW_ORDERS);
    private static final List<String> DEADLINE_KEYS = Stream.concat(RULES.stream(), Stream.of(SysParamKeyEnum.CRM_DAYS_IN_ADVANCE))
            .map(SysParamKeyEnum::getParamKey).toList();
    private static final List<String> PARAM_KEYS = Stream.concat(DEADLINE_KEYS.stream(),
            Stream.of(SysParamKeyEnum.CRM_OPEN_POOL_SWITCH.getParamKey())).toList();

    @Resource
    private SysParamSettingMapper paramSettingMapper;

    /**
     * 一次读取组织当前已提交的参数，列表、摘要和漏斗复用同一请求内的值。
     *
     * @param request 待设置组织参数的查询对象
     * @param orgId 组织 ID
     * @param tenantId 租户 ID
     */
    public void prepare(PermissionParamVo request, Long orgId, Long tenantId) {
        Map<String, SysParamSetting> settings = paramSettingMapper.selectCrmFollowupSettings(orgId, tenantId, PARAM_KEYS, false)
                .stream().collect(Collectors.toMap(SysParamSetting::getParamKey, Function.identity()));
        Map<String, Object> params = request.getParams();
        for (int index = 0; index < RULES.size(); index++) {
            params.put("followupRule" + index, days(settings.get(RULES.get(index).getParamKey())));
        }
        SysParamSetting pool = settings.get(SysParamKeyEnum.CRM_OPEN_POOL_SWITCH.getParamKey());
        params.put("followupOpenPool", pool == null || Boolean.parseBoolean(pool.getParamValue()));
        SysParamSetting warning = settings.get(SysParamKeyEnum.CRM_DAYS_IN_ADVANCE.getParamKey());
        Integer advanceDays = warningAdvanceDays(warning == null ? null : warning.getParamValue());
        Date now = new Date();
        LocalDate today = now.toInstant().atZone(ZONE).toLocalDate();
        params.put("followupNow", now);
        params.put("followupToday", Date.from(today.atStartOfDay(ZONE).toInstant()));
        params.put("scheduleAdvanceDays", advanceDays);
        params.put("scheduleStartAt", advanceDays == null ? null : params.get("followupToday"));
        params.put("scheduleEndAt", advanceDays == null ? null
                : Date.from(today.plusDays((long) advanceDays + 1).atStartOfDay(ZONE).toInstant()));
        log.debug("已读取待跟进组织参数，orgId={}, parameterCount={}", orgId, settings.size());
    }

    /**
     * 判断参数是否会改变客户期限或提醒。
     *
     * @param paramKey 参数键
     * @return 是否参与客户期限重算
     */
    public static boolean affectsDeadlines(String paramKey) {
        return DEADLINE_KEYS.contains(paramKey);
    }

    /**
     * 在持有组织锁时读取实际生效配置，避开事务旧快照和参数缓存。
     *
     * @param orgId 组织
     * @param tenantId 租户
     * @return 按参数键索引的有效天数，缺失值不进入映射
     */
    public Map<String, Integer> lockDeadlineDays(Long orgId, Long tenantId) {
        return paramSettingMapper.selectCrmFollowupSettings(orgId, tenantId, DEADLINE_KEYS, true).stream()
                .filter(setting -> StringUtils.isNotBlank(setting.getParamValue()))
                .collect(Collectors.toMap(SysParamSetting::getParamKey, setting -> warningAdvanceDays(setting.getParamValue())));
    }

    /**
     * 将组织预警参数转换为实际生效的提前天数。
     *
     * @param value 原参数值
     * @return 有效的提前天数，未配置时为空
     */
    public static Integer warningAdvanceDays(String value) {
        return StringUtils.isBlank(value) ? null : Math.max(Integer.parseInt(value.trim()), 0);
    }

    /**
     * 缺省天数代表未配置该规则，负数沿用按零处理的业务口径。
     */
    private Integer days(SysParamSetting setting) {
        return setting == null || StringUtils.isBlank(setting.getParamValue()) ? null
                : Math.max(Integer.parseInt(setting.getParamValue()), 0);
    }
}
