package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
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
import java.util.Objects;

/**
 * 员工目标表
 *
 * @author lwk
 * @date 2025/11/18
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("sale_quota_emp")
@ApiModel(value = "SaleQuotaEmp对象", description = "员工目标表")
public class SaleQuotaEmp extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = 5942091533213095186L;

    @ApiModelProperty(value = "主键ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "目标类型(年:1,月:2)")
    private Integer type;

    //--------基本信息--------------
    @ApiModelProperty(value = "年份")
    private Integer year;

    @ApiModelProperty(value = "部门ID")
    private Long deptId;

    @ApiModelProperty(value = "部门名称")
    private String deptName;

    @ApiModelProperty(value = "父部门ID")
    private Long parentId;

    @ApiModelProperty(value = "部门负责人")
    private Long deptLeader;

    @ApiModelProperty(value = "部门状态")
    private Integer deptStatus;

    @ApiModelProperty(value = "员工ID")
    private Long userId;

    // 目标参数中的司龄
    @ApiModelProperty(value = "司龄（月）")
    private Integer seniorityMonths;

    //未分配目标=业绩目标-各月业绩目标总额
    @ApiModelProperty(value = "未分配目标")
    private BigDecimal unassignedQuota;

    //--------员工目标设定--------------
    @ApiModelProperty(value = "月份（1-12）")
    private Integer month;

    //依据目标参数，计算出的
    @ApiModelProperty(value = "月基础目标")
    private BigDecimal baseQuota;

    //依据目标参数，计算出的
    @ApiModelProperty(value = "月成本目标")
    private BigDecimal costQuota;

    //依据目标参数，计算出的
    @ApiModelProperty(value = "月业绩目标")
    private BigDecimal performanceQuota;

    //依据目标参数，计算出的
    @ApiModelProperty(value = "月挑战目标")
    private BigDecimal challengeQuota;

    //用户保存的确认数据
    @ApiModelProperty(value = "月业绩目标确认值")
    private BigDecimal performanceQuotaConfirm;

    //用户保存的确认数据
    @ApiModelProperty(value = "月挑战目标确认值")
    private BigDecimal challengeQuotaConfirm;

    //用户状态 0禁用 1启用
    @ApiModelProperty(value = "用户状态")
    private Integer userStatus;

    //--------部门目标设定使用--------------
    @ApiModelProperty(value = "薪酬任务目标")
    private BigDecimal salaryPerformanceQuota;

    @ApiModelProperty(value = "增量任务目标")
    private BigDecimal growthPerformanceQuota;

    @ApiModelProperty(value = "分摊目标")
    private BigDecimal allocatedQuota;

    @ApiModelProperty(value = "0正常 1已离职 2已调岗")
    private Integer status;

    @ApiModelProperty(value = "保留截止月1-12（0 表示整年清零）")
    private Integer disableMonth;

    @ApiModelProperty
    private Long paramId;

    public String groupByDeptIdAndUserId() {
        return deptId + "_" + userId;
    }

    public String groupByDeptIdAndUserIdAndMonth() {
        return deptId + "_" + userId + "_" + month;
    }

    public BigDecimal getPerformanceQuotaCal() {
        return Objects.isNull(this.performanceQuotaConfirm)
                ? this.performanceQuota : this.performanceQuotaConfirm;
    }

    public BigDecimal getChallengeQuotaCal() {
        return Objects.isNull(this.challengeQuotaConfirm)
                ? this.challengeQuota : this.challengeQuotaConfirm;
    }
}
