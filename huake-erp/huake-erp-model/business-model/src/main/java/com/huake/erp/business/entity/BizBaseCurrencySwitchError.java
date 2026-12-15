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
import java.util.Date;

/**
 * 本位币切换异常清单(BizBaseCurrencySwitchError)实体类
 *
 * <p>GGXM-2285：预检与执行阶段发现的不可自动换算记录（业务日期为空/目标币别无汇率/对账不平）。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Setter
@Getter
@ToString
@TableName(value = "biz_base_currency_switch_error")
@ApiModel(value = "BizBaseCurrencySwitchError", description = "本位币切换异常清单-实体类")
public class BizBaseCurrencySwitchError implements Serializable {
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
     * 记录id
     */
    @ApiModelProperty("记录id")
    @TableField("row_id")
    private Long rowId;

    /**
     * 单号
     */
    @ApiModelProperty("单号")
    @TableField("bill_code")
    private String billCode;

    /**
     * 涉及币别
     */
    @ApiModelProperty("涉及币别")
    @TableField("currency_name")
    private String currencyName;

    /**
     * 业务日期
     */
    @ApiModelProperty("业务日期")
    @TableField("biz_date")
    private Date bizDate;

    /**
     * 异常类型: 1业务日期为空 2目标币别无汇率数据 3对账不平
     */
    @ApiModelProperty("异常类型: 1业务日期为空 2目标币别无汇率数据 3对账不平")
    @TableField("error_type")
    private Integer errorType;

    /**
     * 原因说明
     */
    @ApiModelProperty("原因说明")
    @TableField("error_desc")
    private String errorDesc;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @TableField("create_time")
    private Date createTime;
}
