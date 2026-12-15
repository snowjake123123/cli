package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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

@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("sale_quota_param")
@ApiModel(value = "SaleQuotaParam对象", description = "目标参数表")
public class SaleQuotaParam extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 3335380447689741182L;


    @ApiModelProperty(value = "主键ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "目标年份")
    private Integer year;

    @ApiModelProperty(value = "员工ID")
    private Long userId;

    @ApiModelProperty(value = "部门ID")
    private Long deptId;

    @ApiModelProperty(value = "部门名称")
    private String deptName;

    @ApiModelProperty("司龄（月）")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer seniorityMonthsConfirm;

    @ApiModelProperty(value = "上一年实收总额（元）修改值")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal lastYearReceiveTotalConfirm;

    @ApiModelProperty("上一年在职月份（月）")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer lastJobMonthsConfirm;

    @ApiModelProperty(value = "销售月度薪酬（元）")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal monthlySalary;

    @ApiModelProperty(value = "员工福利系数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal welfareCoef;

    @ApiModelProperty(value = "销售提成系数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal commissionCoef;

    @ApiModelProperty(value = "成本分摊系数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal costAllocCoef;

    @ApiModelProperty(value = "岗位业绩系数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal postPerformanceCoef;

    @ApiModelProperty(value = "平均毛利润率")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal avgGrossRate;

    @ApiModelProperty(value = "目标净利润率")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal targetNetRate;

    @ApiModelProperty(value = "员工增长系数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal growthCoef;

    @ApiModelProperty(value = "月度挑战系数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal monthlyChallengeCoef;

    @ApiModelProperty(value = "人工成本系数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal laborCostCoef;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 检查月度人工成本是否可计算（是否已配置）
     * 月度人工成本（T） = 销售月度薪酬S × (1 + 员工福利系数B） / (1 - 销售提成系数C）
     *
     * @return boolean
     */
    public boolean checkLaborCost() {
        return this.getMonthlySalary() != null && this.getWelfareCoef() != null && this.getCommissionCoef() != null;
    }

    /**
     * 检查月度分摊人工成本是否可计算（是否已配置）
     * 销售月度分摊人工成本（F） = 销售员工月度人工成本T × (1 + 成本分摊系数OC）
     *
     * @return boolean
     */
    public boolean checkAllocCost() {
        return checkLaborCost() && this.getCostAllocCoef() != null;
    }

    /**
     * 检查基础目标是否可计算（是否已配置）
     * 基础目标 = 销售员工月度人工成本T / 平均毛利润率M
     *
     * @return boolean
     */
    public boolean checkBaseQuota() {
        return checkLaborCost() && this.getAvgGrossRate() != null;
    }

    /**
     * 检查成本目标是否可计算（是否已配置）
     * 成本目标 = (销售员工月度分摊人工成本F/人工成本系数H) / 平均毛利润率M
     *
     * @return boolean
     */
    public boolean checkCostQuota() {
        return checkAllocCost() && this.getLaborCostCoef() != null && this.getAvgGrossRate() != null;
    }

}
