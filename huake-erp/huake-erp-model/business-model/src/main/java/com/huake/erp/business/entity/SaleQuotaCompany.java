package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * 公司目标
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("sale_quota_company")
@ApiModel(value = "SaleQuotaCompany对象", description = "公司目标表")
public class SaleQuotaCompany extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 4023138033282240748L;

    @ApiModelProperty(value = "主键ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "公司ID")
    private Long orgId;

    @ApiModelProperty(value = "目标年份")
    private Integer year;

    @ApiModelProperty(value = "历史总基础目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal totalBaseQuota;

    @ApiModelProperty(value = "历史总成本目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal totalCostQuota;

    @ApiModelProperty(value = "历史总任务目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal totalTaskQuota;

    @ApiModelProperty(value = "总业绩目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal totalPerformanceQuota;
    
    @ApiModelProperty(value = "总业绩目标同比")
    @TableField(exist = false)
    @BigDecimalCustomize(scale = 4)
    private BigDecimal totalPerformanceQuotaYoY;

    @ApiModelProperty(value = "总挑战目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal totalChallengeQuota;
    
    @ApiModelProperty(value = "总挑战目标同比")
    @TableField(exist = false)
    @BigDecimalCustomize(scale = 4)
    private BigDecimal totalChallengeQuotaYoY;
    
    @ApiModelProperty(value = "默认总业绩目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal totalPerformanceQuotaDefault;
    
    @ApiModelProperty(value = "默认总挑战目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal totalChallengeQuotaDefault;

    @ApiModelProperty(value = "未分配业绩目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal unassignedTaskQuota;

    @ApiModelProperty(value = "未分配挑战目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal unassignedChallengeQuota;

    @ApiModelProperty(value = "往年订单总额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal lastYearOrderTotal;

    @ApiModelProperty(value = "往年实收总额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal lastYearReceiveTotal;

    @ApiModelProperty(value = "版本名称yyyyMMddHHmmss")
    private String version;

    public BigDecimal getTotalPerformanceQuotaCal() {
        return Objects.isNull(this.totalPerformanceQuota)
                ? this.totalPerformanceQuotaDefault : this.totalPerformanceQuota;
    }

    public BigDecimal getTotalChallengeQuotaCal() {
        return Objects.isNull(this.totalChallengeQuota)
                ? this.totalChallengeQuotaDefault : this.totalChallengeQuota;
    }
}
