package com.huake.erp.business.service;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.NumberUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.SysParamSetting;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.system.service.SysParamSettingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 销售订单完成条件参数解析服务。
 *
 * <p>读取组织级参数 SALE_ORDER_COMPLETED_CONDITIONS（多选：1已出运、2已收款、3已开票），
 * 供内销、出口订单的完成判定与逆向联动统一取用；参数未配置或取值非法时降级为默认值“已出运+已收款”。</p>
 *
 * @author 杨海生
 * @since 2026-09-01
 */
@Slf4j
@Service
public class BizSaleOrderCompleteConditionService {

    /**
     * 完成条件允许的取值：1已出运、2已收款、3已开票。
     */
    private static final Set<Integer> ALLOWED_VALUES = Set.of(1, 2, 3);

    /**
     * 参数未配置或取值非法时的默认值：已出运+已收款。
     */
    public static final String DEFAULT_VALUE = "1,2";

    /**
     * 完成条件：已出运。
     */
    public static final int CONDITION_SHIPMENT = 1;

    /**
     * 完成条件：已收款。
     */
    public static final int CONDITION_RECEIPT = 2;

    /**
     * 完成条件：已开票。
     */
    public static final int CONDITION_INVOICED = 3;

    @Resource
    private SysParamSettingService sysParamSettingService;

    /**
     * 查询当前登录用户所属组织勾选的销售订单完成条件集合。
     *
     * @param orgId 组织id
     * @return 勾选的完成条件值集合，至少包含一个元素
     */
    public Set<Integer> getCheckedConditions(Long orgId) {
        return getCheckedConditions(orgId, SecurityUtil.getUser().getTenantId());
    }

    /**
     * 查询指定组织勾选的销售订单完成条件集合。
     *
     * <p>参数未配置、取值非法或读取异常时降级为默认值，不阻断订单流程。</p>
     *
     * @param orgId    组织id
     * @param tenantId 租户id
     * @return 勾选的完成条件值集合，至少包含一个元素
     */
    public Set<Integer> getCheckedConditions(Long orgId, Long tenantId) {
        String paramValue = null;
        try {
            SysParamSetting setting = sysParamSettingService.getParamValueByKeyAndOrg(
                    SysParamKeyEnum.SALE_ORDER_COMPLETED_CONDITIONS.getParamKey(), orgId, tenantId);
            paramValue = Objects.isNull(setting) ? null : setting.getParamValue();
        } catch (ServiceException e) {
            log.warn("读取销售订单完成条件参数失败，按默认值处理，orgId：{}，tenantId：{}", orgId, tenantId);
        }
        Set<Integer> conditions = parseConditionValues(paramValue);
        if (conditions.isEmpty()) {
            log.warn("销售订单完成条件参数为空或非法，降级为默认值{}，orgId：{}，paramValue：{}", DEFAULT_VALUE, orgId, paramValue);
            conditions = parseConditionValues(DEFAULT_VALUE);
        }
        return conditions;
    }

    /**
     * 解析参数值为完成条件集合，非法内容直接忽略。
     *
     * @param paramValue 逗号分隔的条件值
     * @return 合法的条件值集合
     */
    public Set<Integer> parseConditionValues(String paramValue) {
        if (CharSequenceUtil.isBlank(paramValue)) {
            return Collections.emptySet();
        }
        Set<Integer> conditions = new HashSet<>();
        for (String value : paramValue.split(",")) {
            String trimmed = value.trim();
            if (NumberUtil.isInteger(trimmed)) {
                Integer condition = Integer.valueOf(trimmed);
                if (ALLOWED_VALUES.contains(condition)) {
                    conditions.add(condition);
                }
            }
        }
        return conditions;
    }

    /**
     * 是否勾选“已出运”完成条件。
     *
     * @param orgId 组织id
     * @return true表示勾选
     */
    public boolean isCheckedShipment(Long orgId) {
        return getCheckedConditions(orgId).contains(CONDITION_SHIPMENT);
    }

    /**
     * 是否勾选“已收款”完成条件。
     *
     * @param orgId 组织id
     * @return true表示勾选
     */
    public boolean isCheckedReceipt(Long orgId) {
        return getCheckedConditions(orgId).contains(CONDITION_RECEIPT);
    }

    /**
     * 是否勾选“已开票”完成条件。
     *
     * @param orgId 组织id
     * @return true表示勾选
     */
    public boolean isCheckedInvoiced(Long orgId) {
        return getCheckedConditions(orgId).contains(CONDITION_INVOICED);
    }
}
