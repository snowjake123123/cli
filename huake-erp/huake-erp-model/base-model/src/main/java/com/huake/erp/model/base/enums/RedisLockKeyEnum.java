package com.huake.erp.model.base.enums;

import cn.hutool.core.text.CharSequenceUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 分布式锁-Key枚举
 *
 * @author wangkai
 * @since 2023-04-06
 **/
@Getter
@AllArgsConstructor
public enum RedisLockKeyEnum {
    /**
     * 消除警告
     */
    WMS_INVENTORY("wms_inventory:{}", "库存变更锁", 3, 10),
    /**
     * key：wms_inv_warning_refresh:租户id:组织id:规则id
     */
    WMS_INV_WARNING_REFRESH("wms_inv_warning_refresh:{}:{}:{}", "库存预警规则刷新锁", 30, 0),
    /**
     * key：单据类型:sys_doc:单据类型:组织id:单据id   val：K:userId（当前操作人id）V:当前操作人姓名
     */
    BUSINESS_ORDER_LOCK("sys_doc:{}:{}:{}", "系统制单锁单", 3, 1200),
    /**
     * 下游单据生成锁：源单类型、源单主键、目标单据类型。
     */
    BIZ_DOWNSTREAM_GENERATE("biz:downstream:generate:{}:{}:{}", "下游单据生成锁", 3, 120),
    /**
     * key：take_stock_bill:组织id:单据id   val：仓库id
     */
    TAKE_STOCK_BILL("take_stock_bill:{}:{}", "盘点单库存变更锁", 2, 0),
    /**
     * key：take_stock_pd:单据id:产品信息id   val：K:userId（当前操作人id）V:当前操作人姓名
     */
    TAKE_STOCK_PRODUCT("take_stock_pd:{}:{}", "盘点单产品详情按钮锁", 2, 86400),
    /**
     * key：mail_send_sync_lock:accountId
     */
    MAIL_SEND_SYNC_LOCK("mail_send_sync_lock:{}", "邮箱发件锁", 3, 3),
    /**
     * key：meeting_summary_lock:会议id:当前操作人（锁持有人）id
     */
    MEETING_SUMMARY_LOCK("meeting_summary_lock:{}:{}", "会议详情编辑纪要锁", 3, 1800),
    /**
     * key：SYNC_BATCH_MODIFY_LOCK:id:（锁持所有人）id
     */
    SYNC_BATCH_MODIFY_LOCK("sync_batch_modify_lock:{}", "批量修改产品档案id", 3, 1800),
    /**
     * key：batch_modify_supplier_lock:组织id：当前操作人id
     */
    BATCH_MODIFY_SUPPLIER_LOCK("batch_modify_supplier_lock:{}:{}", "批量修改供应商档案锁", 3, 1800),
    /**
     * key：batch_modify_open_crm_lock:组织id：当前操作人id
     */
    BATCH_MODIFY_OPEN_CRM_LOCK("batch_modify_open_crm_lock:{}:{}", "批量修改公海客户档案锁", 3, 1800),
    /**
     * key：batch_modify_crm_lock:组织id：当前操作人id
     */
    BATCH_MODIFY_CRM_LOCK("batch_modify_crm_lock:{}:{}", "批量修改私海客户档案锁", 3, 1800),
    /**
     * key：batch_modify_crm_lock:组织id：当前操作人id
     */
    BATCH_MODIFY_MONITOR_CRM_LOCK("batch_modify_crm_lock:{}:{}", "批量修改私海客户档案锁", 3, 1800),

    BO_CLUE_CANCEL_ALLOCATION_LOCK("batch_cancel_allocation_lock:{}", "线索取消分配锁", 3, 1800),
    /**
     * key：batch_modify_sale_quota_lock:组织id：当前操作人id
     */
    BATCH_MODIFY_SALE_QUOTA_LOCK("batch_modify_sale_quota_lock:{}:{}", "批量修改销售目标参数锁", 3, 1800),
    /**
     * key：edm_umail_campaign_operate_lock:活动id
     */
    UMAIL_CAMPAIGN_OPERATE_LOCK("edm_umail_campaign_operate_lock:{}", "UMail活动操作锁", 3, 300),
    PAYMENT_RED_FLUSH_LOCK("payment_red_flush_lock:{}", "付款单红冲锁", 3, 300),
    PAYMENT_SOURCE_ORDER_RED_FLUSH_LOCK("payment_source_order_red_flush_lock:{}", "付款单源单红冲锁", 3, 300),
    /**
     * key：batch_modify_post_lock:组织id：当前操作人id
     */
    BATCH_MODIFY_POST_LOCK("batch_modify_post_lock:{}:{}", "批量修改岗位锁", 3, 1800),
    /**
     * key：batch_modify_grade_level_lock:组织id：当前操作人id
     */
    BATCH_MODIFY_GRADE_LEVEL_LOCK("batch_modify_grade_level_lock:{}:{}", "批量修改职级锁", 3, 1800);
    /**
     * Key模板
     */
    private final String keyTemp;
    /**
     * 描述
     */
    private final String desc;
    /**
     * 锁获取最大等待时间，单位：秒
     */
    private final int waitTime;
    /**
     * 锁自动释放时间，单位：秒
     */
    private final int leaseTime;

    /**
     * 获取锁Key
     *
     * @param params 参数
     * @return Key
     */
    public String getRealKey(Object... params) {
        return CharSequenceUtil.format(getKeyTemp(), params);
    }
}
