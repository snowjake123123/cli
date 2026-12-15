package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;

/**
 * 组织本位币切换批次表(BizBaseCurrencySwitchBatch)实体类
 *
 * <p>GGXM-2285：记录一次本位币切换的全生命周期状态。状态机：
 * 0预检中 1待执行 2执行中 3已完成 4执行失败恢复中
 * 5已恢复(可重新发起) 6已取消 7执行前校验失败(到点预检未通过，未动数据可重新发起)。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "biz_base_currency_switch_batch")
@ApiModel(value = "BizBaseCurrencySwitchBatch", description = "组织本位币切换批次表-实体类")
public class BizBaseCurrencySwitchBatch extends BaseModel {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键(雪花)
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键(雪花)")
    private Long id;

    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    @TableField("org_id")
    private Long orgId;

    /**
     * 原本位币id
     */
    @ApiModelProperty("原本位币id")
    @TableField("from_currency_id")
    private Long fromCurrencyId;

    /**
     * 原本位币
     */
    @ApiModelProperty("原本位币")
    @TableField("from_currency_name")
    private String fromCurrencyName;

    /**
     * 目标本位币id
     */
    @ApiModelProperty("目标本位币id")
    @TableField("to_currency_id")
    private Long toCurrencyId;

    /**
     * 最后新建或改期的用户 ID，后台执行和取消不覆盖。
     */
    @ApiModelProperty("最后设置计划的操作人ID")
    @TableField("operator_id")
    private Long operatorId;

    /**
     * 目标本位币
     */
    @ApiModelProperty("目标本位币")
    @TableField("to_currency_name")
    private String toCurrencyName;

    /**
     * 批次状态: 0预检中 1待执行 2执行中 3已完成 4执行失败恢复中
     * 5已恢复(可重新发起) 6已取消 7执行前校验失败
     */
    @ApiModelProperty("批次状态: 0预检中 1待执行 2执行中 3已完成 4执行失败恢复中 5已恢复 6已取消 7执行前校验失败")
    @TableField("status")
    private Integer status;

    /**
     * 计划执行时间(历史NULL=立即执行;已到期则立即触发)
     */
    @ApiModelProperty("定时执行时间(NULL=立即执行)")
    @TableField("scheduled_time")
    private Date scheduledTime;

    /**
     * 终态结果通知是否已持久化：0 待发送，1 已发送或升级前历史记录免补发。
     */
    @ApiModelProperty("终态通知是否已发送")
    @TableField("result_notification_sent")
    private Integer resultNotificationSent;

    /**
     * 预检结果摘要(受影响表/行数/日期范围/兜底统计)
     */
    @ApiModelProperty("预检结果摘要(受影响表/行数/日期范围/兜底统计)")
    @TableField("precheck_summary")
    private String precheckSummary;

    /**
     * 完成校验摘要(对账结果)
     */
    @ApiModelProperty("完成校验摘要(对账结果)")
    @TableField("verify_summary")
    private String verifySummary;

    /**
     * 失败原因
     */
    @ApiModelProperty("失败原因")
    @TableField("error_msg")
    private String errorMsg;

    /**
     * 业务日期兜底create_time的记录数(E-01)
     */
    @ApiModelProperty("业务日期兜底create_time的记录数(E-01)")
    @TableField("fallback_date_count")
    private Integer fallbackDateCount;

    /**
     * 执行开始时间
     */
    @ApiModelProperty("执行开始时间")
    @TableField("start_time")
    private Date startTime;

    /**
     * 执行结束时间
     */
    @ApiModelProperty("执行结束时间")
    @TableField("end_time")
    private Date endTime;
}
