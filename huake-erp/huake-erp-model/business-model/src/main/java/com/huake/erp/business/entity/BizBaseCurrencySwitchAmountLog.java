package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 本位币切换重算明细(BizBaseCurrencySwitchAmountLog)实体类
 *
 * <p>GGXM-2285：行级金额快照（旧值/新值/汇率），审计与失败恢复双用途。失败恢复时按
 * old_amount 回写业务表即可还原切换前状态。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Setter
@Getter
@ToString
@TableName(value = "biz_base_currency_switch_amount_log")
@ApiModel(value = "BizBaseCurrencySwitchAmountLog", description = "本位币切换重算明细(审计与恢复依据)-实体类")
public class BizBaseCurrencySwitchAmountLog implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键(雪花)
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键(雪花)")
    private Long id;

    /**
     * 切换批次id
     */
    @ApiModelProperty("切换批次id")
    @TableField("batch_id")
    private Long batchId;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    @TableField("tenant_id")
    private Long tenantId;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    @TableField("org_id")
    private Long orgId;

    /**
     * 业务表名
     */
    @ApiModelProperty("业务表名")
    @TableField("table_name")
    private String tableName;

    /**
     * 本位金额字段名
     */
    @ApiModelProperty("本位金额字段名")
    @TableField("column_name")
    private String columnName;

    /**
     * 记录id
     */
    @ApiModelProperty("记录id")
    @TableField("row_id")
    private Long rowId;

    /**
     * 旧本位金额
     */
    @ApiModelProperty("旧本位金额")
    @TableField("old_amount")
    private BigDecimal oldAmount;

    /**
     * 新本位金额
     */
    @ApiModelProperty("新本位金额")
    @TableField("new_amount")
    private BigDecimal newAmount;

    /**
     * 成本JSON或十位收款汇率的切换前原文，失败时精确恢复。
     */
    @TableField("old_payload")
    private String oldPayload;

    /**
     * 成本JSON或十位收款汇率的切换后原文，用于批量读回核验。
     */
    @TableField("new_payload")
    private String newPayload;

    /**
     * 换算采用的业务日期
     */
    @ApiModelProperty("换算采用的业务日期")
    @TableField("biz_date")
    private Date bizDate;

    /**
     * 换算采用的汇率(JSON：fromToCny=旧本位->CNY牌价 / toToCny=新本位->CNY牌价 / crossRate=两跳合并交叉汇率；池对齐等无汇率场景为空)
     */
    @ApiModelProperty("换算采用的汇率(JSON：fromToCny=旧本位->CNY / toToCny=新本位->CNY / crossRate=合并交叉汇率)")
    @TableField("rate_used")
    private String rateUsed;

    /**
     * 重算时间
     */
    @ApiModelProperty("重算时间")
    @TableField("recalc_time")
    private Date recalcTime;
}
