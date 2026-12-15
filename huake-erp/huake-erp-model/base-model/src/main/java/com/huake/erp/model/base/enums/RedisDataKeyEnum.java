package com.huake.erp.model.base.enums;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ObjectUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Redis数据Key枚举
 *
 * @author wangkai
 * @since 2023-07-13
 */
@Getter
@AllArgsConstructor
public enum RedisDataKeyEnum {
    /**
     * Key模板命名规则：[]代表非必须
     * 业务模块[:业务模块:业务模块...]:[{自定参数}:{自定参数}...]
     * {租户ID:组织ID:} 前缀为自动拼接，无需命名
     */
    // 临时消息，存储未读消息; 参数: 用户ID
    MESSAGE_TEMPORARY("message:{}", 60 * 60 * 24 * 30),
    // 正在操作的仓库；参数: 仓库ID
    WAREHOUSE_IS_OPERATING("warehouseIsOperating:{}", 60 * 5),
    WMS_ENTRY_IS_OPERATING("wmsEntryIsOperating:{}", 60 * 5),
    WMS_INVOICE_OPERATING("wmsInvoiceOperation:{}", 60 * 5),
    WMS_INVOICE_SOURCE_OPERATING("wmsInvoiceSourceOperation:{}:{}", 60 * 5),
    WMS_PACKING_IS_OPERATING("wmsPackingIsOperating:{}", 60 * 5),
    PM_ENTRY_IS_OPERATING("pmEntryIsOperating:{}", 60 * 5),
    PM_OUTSOURCING_ENTRY_IS_OPERATING("pmOutsourcingEntryIsOperating:{}", 60 * 5),
    SALE_RETURN_ENTRY_IS_OPERATING("saleReturnEntryIsOperating:{}", 60 * 5),

    PM_RETURN_ENTRY_IS_OPERATING("pmReturnEntryIsOperating:{}", 60 * 5),
    WMS_OUT_BOUND_IS_OPERATING("wmsOutBoundIsOperating:{}", 60 * 5),
    WMS_OTHER_OUT_IS_OPERATING("wmsOtherOutIsOperating:{}", 60 * 5),
    FMS_PAYMENT_APPLY_IS_OPERATING("fmsPaymentApplyIsOperating:{}", 60 * 5),
    WMS_RETURN_OUT_BOUND_IS_OPERATING("wmsReturnOutBoundIsOperating:{}", 60 * 5),
    SUPPLY_RETURN_IS_OPERATING("supplyReturnIsOperating:{}:{}", 60 * 5),
    //在线用户
    ONLINE_USERS("online_users", 15),
    // 供应商批量更新全选数据,参数: 用户ID:更新批次id
    SUPPLIER_BATCH_UPDATE("supplierBatchUpdate:{}:{}", 60 * 5),
    // 公海客户批量更新全选数据,参数: 用户ID:更新批次id
    OPEN_CRM_BATCH_UPDATE("openCrmBatchUpdate:{}:{}", 60 * 5),
    // 公海客户批量分配全选数据,参数: 用户ID:更新批次id
    OPEN_CRM_BATCH_ALLOT("openCrmBatchAllot:{}:{}", 60 * 5),
    // 私海客户批量更新全选数据,参数: 用户ID:更新批次id
    CRM_BATCH_UPDATE("crmBatchUpdate:{}:{}", 60 * 5),
    // 私海客户批量交接全选数据,参数: 用户ID:更新批次id
    CRM_BATCH_CHANGE("crmBatchChange:{}:{}", 60 * 5),
    // 私海客户批量更新全选数据,参数: 用户ID:更新批次id
    MONITOR_CRM_BATCH_UPDATE("monitorCrmBatchUpdate:{}:{}", 60 * 5),
    // 私海客户批量交接全选数据,参数: 用户ID:更新批次id
    MONITOR_CRM_BATCH_CHANGE("monitorCrmBatchChange:{}:{}", 60 * 5),
    // 租户存储是否超限数据,参数: 租户id
    TENANT_CAPACITY_IS_OVER("tenantCapacityIsOver", 60 * 60 * 23),
    // 销售目标参数批量更新全选数据,参数: 用户ID:更新批次id
    SALE_QUOTA_PARAM_BATCH_UPDATE("saleQuotaParamBatchUpdate:{}:{}", 60 * 5),
    // 冲突检测配置
    CRM_CONFLICT_CONFIG("crmConflictConfig", 60 * 60 * 23),
    // umail客群中客户分页查询
    UMAIL_CUSTOMER_GROUP_PAGE("edmUmailCustomerFilterData:{}:{}", 60 * 60 * 2),
    // 跟单配置
    FOLLOWER_CONFIG("followerConfig", 60 * 60 * 23),
    // 跟单轮流分配序号；参数: 配置ID
    FOLLOWER_ALLOCATION_INDEX("followerAllocationIndex:{}", 60 * 60 * 24 * 31),
    // 跟单轮流分配时间；参数: 配置ID
    FOLLOWER_ALLOCATION_TIME("followerAllocationTime:{}", 60 * 60 * 24 * 31),
    // 定向规则轮流分配序号；参数: 规则ID
    FOLLOWER_DIRECT_RULE_INDEX("followerDirectRuleIndex:{}", 60 * 60 * 24 * 31),
    // 定向规则轮流分配时间；参数: 规则ID
    FOLLOWER_DIRECT_RULE_TIME("followerDirectRuleTime:{}", 60 * 60 * 24 * 31),
    HR_POST_BATCH_UPDATE("hrPostBatchUpdate:{}:{}", 60 * 5),
    HR_GRADE_LEVEL_BATCH_UPDATE("hrGradeLevelBatchUpdate:{}:{}", 60 * 5);

    /**
     * Key模板
     */
    private final String keyTemp;
    /**
     * 自动失效时间，单位：秒， 0=不自动过期
     */
    private final long expire;
    private static final String COLONS = ":";
    private static final String TENANT = "{TENANT_ID}";
    private static final String ORG = "{ORG_ID}";

    /**
     * {租户ID:组织ID:} 前缀为自动拼接，无需命名
     */
    private static final String PREFIX = TENANT + COLONS + ORG + COLONS;

    /**
     * 获取Key
     *
     * @param params 参数
     * @return Key
     */
    public String getRealKey(Long tenantId, Long orgId, Object... params) {
        String prefix = PREFIX.replace(TENANT, String.valueOf(tenantId)).replace(ORG, String.valueOf(orgId));
        return CharSequenceUtil.format("{}{}", prefix, CharSequenceUtil.format(getKeyTemp(), params));
    }

    public static String getRealKey(RedisDataKeyEnum redisDataKeyEnum, Object... params) {
        // 初始化定义好的长度
        StringBuilder sbuf = new StringBuilder(redisDataKeyEnum.getKeyTemp().length() + 100);
        sbuf.append(ArrayUtil.isEmpty(params) ? redisDataKeyEnum.getKeyTemp() + COLONS : redisDataKeyEnum.getKeyTemp());
        if (!ArrayUtil.isEmpty(params)) {
            for (Object param : params) {
                sbuf.append(ObjectUtil.isNull(param) ? COLONS : COLONS + param);
            }
        }
        return sbuf.toString();
    }
}
