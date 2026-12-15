package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 库存预警规则表
 *
 * @author system
 * @since 2023-04-03
 */
@Getter
@Setter
@TableName(value = "wms_inv_warning_rule")
@ApiModel(value = "WmsInvWarningRule对象", description = "库存预警规则表")
public class WmsInvWarningRule implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @ApiModelProperty(value = "主键ID")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 预警规则名称（不可重复）
     */
    @ApiModelProperty(value = "预警规则名称（不可重复）")
    private String ruleName;

    /**
     * 预警仓库IDs（多个逗号分隔，空表示全量仓库）
     */
    @ApiModelProperty(value = "预警仓库IDs（多个逗号分隔，空表示全量仓库）")
    private String warningWarehouseIds;

    /**
     * 提醒方式：1-实时提示，2-定时提示
     */
    @ApiModelProperty(value = "提醒方式：1-实时提示，2-定时提示")
    private Integer remindType;

    /**
     * 通知人IDs（多个逗号分隔）
     */
    @ApiModelProperty(value = "通知人IDs（多个逗号分隔）")
    private String notifyUserIds;

    /**
     * 通知方式：1-邮件通知，2-消息通知，3-两者都有
     */
    @ApiModelProperty(value = "通知方式：1-邮件通知，2-消息通知")
    private String notifyWay;

    /**
     * 预警类型：1-库存预警，2-效期预警，3-呆滞库存预警
     */
    @ApiModelProperty(value = "预警类型：1-库存预警，2-效期预警，3-呆滞库存预警")
    private Integer warningType;

    /**
     * 预警级别：1-普通，2-警告，3-紧急
     */
    @ApiModelProperty(value = "预警级别：1-普通，2-警告，3-紧急")
    private Integer warningLevel;

    /**
     * 预警方式：1-库存百分比预警，2-库存阈值预警
     */
    @ApiModelProperty(value = "预警方式：1-库存百分比预警，2-库存阈值预警")
    private Integer warningMode;

    /**
     * 最大基准库存数（百分比预警用）
     */
    @ApiModelProperty(value = "最大基准库存数（百分比预警用）")
    private BigDecimal baseMaxStock;

    /**
     * 最大预警百分比（0-100，百分比预警用）
     */
    @ApiModelProperty(value = "最大预警百分比（0-100，百分比预警用）")
    private Integer maxWarningPercent;

    /**
     * 最小基准库存数（百分比预警用）
     */
    @ApiModelProperty(value = "最小基准库存数（百分比预警用）")
    private BigDecimal baseMinStock;

    /**
     * 最小预警百分比（0-100，百分比预警用）
     */
    @ApiModelProperty(value = "最小预警百分比（0-100，百分比预警用）")
    private Integer minWarningPercent;

    /**
     * 最大预警库存（阈值预警用）
     */
    @ApiModelProperty(value = "最大预警库存（阈值预警用）")
    private BigDecimal maxWarningStock;

    /**
     * 最小预警库存（阈值预警用）
     */
    @ApiModelProperty(value = "最小预警库存（阈值预警用）")
    private BigDecimal minWarningStock;

    /**
     * 是否启用：0-禁用，1-启用
     */
    @ApiModelProperty(value = "是否启用：0-禁用，1-启用")
    private Integer isEnable;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    private String remark;

    /**
     * 创建人
     */
    @ApiModelProperty(value = "创建人")
    @TableField(fill = FieldFill.INSERT)
    private String createBy;

    /**
     * 创建时间
     */
    @ApiModelProperty(value = "创建时间")
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 更新人
     */
    @ApiModelProperty(value = "更新人")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private String updateBy;

    /**
     * 更新时间
     */
    @ApiModelProperty(value = "更新时间")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;
}
