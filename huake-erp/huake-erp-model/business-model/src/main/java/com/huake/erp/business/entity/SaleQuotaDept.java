package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.constants.NumberConstants;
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
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

/**
 * 部门目标表
 *
 * @author lwk
 * @date 2025/11/18
 */
@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("sale_quota_dept")
@ApiModel(value = "SaleQuotaDept对象", description = "部门目标表")
public class SaleQuotaDept extends BaseModel implements Serializable {

    @Serial
    private static final long serialVersionUID = -8511902533945460887L;


    @ApiModelProperty(value = "主键ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "部门ID")
    private Long deptId;

    @ApiModelProperty(value = "部门名称")
    private String deptName;

    @ApiModelProperty(value = "部门负责人")
    private Long deptLeader;

    @ApiModelProperty(value = "部门状态")
    private Integer deptStatus;

    @ApiModelProperty(value = "父部门ID")
    private Long parentId;

    @ApiModelProperty(value = "公司目标id")
    private Long companyQuotaId;

    @ApiModelProperty(value = "目标年份")
    private Integer year;

    @ApiModelProperty(value = "业绩目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal performanceQuota;

    @ApiModelProperty(value = "挑战目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal challengeQuota;
    
    @ApiModelProperty(value = "默认业绩目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal performanceQuotaDefault = BigDecimal.ZERO;

    @ApiModelProperty(value = "默认挑战目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal challengeQuotaDefault = BigDecimal.ZERO;
    
    @ApiModelProperty(value = "未分配挑战目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal unassignedChallengeQuota;

    @ApiModelProperty(value = "已分配业绩目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal allocatedQuota;
    
    @ApiModelProperty(value = "已分配挑战目标")
    @TableField(exist = false)
    private BigDecimal allocatedChallengeQuota;

    @ApiModelProperty(value = "未分配业绩目标")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal unassignedTaskQuota;

    @ApiModelProperty(value = "往年订单总额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal lastYearOrderTotal;

    @ApiModelProperty(value = "往年实收总额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal lastYearReceiveTotal;
    
    @ApiModelProperty(value = "挑战系数")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal challengeFactor;

    @ApiModelProperty(value = "组织id")
    private Long orgId;
    
    @ApiModelProperty(value = "是否叶子节点")
    private Boolean isLeaf = true;
    private Boolean hasEmp = false;
    /**
     * 负责人姓名
     */
    @ApiModelProperty("负责人姓名")
    @TableField(exist = false)
    private String leaderName;
    
    @ApiModelProperty(value = "子部门数据")
    @TableField(exist = false)
    private List<SaleQuotaDept> children;

    public BigDecimal getPerformanceQuotaCal() {
        return Objects.isNull(this.performanceQuota)
                ? this.performanceQuotaDefault : this.performanceQuota;
    }

    public BigDecimal getChallengeQuotaCal() {
        return Objects.isNull(this.challengeQuota)
                ? this.challengeQuotaDefault : this.challengeQuota;
    }

    public BigDecimal getChallengeFactor() {
        if (Objects.nonNull(this.challengeFactor)) {
            return this.challengeFactor;
        }
        BigDecimal challengeQuotaCal = this.getChallengeQuotaCal();
        BigDecimal performanceQuotaCal = this.getPerformanceQuotaCal();
        if (Objects.isNull(challengeQuotaCal)
                || Objects.isNull(performanceQuotaCal)
                || performanceQuotaCal.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return challengeQuotaCal.divide(performanceQuotaCal, NumberConstants.TWO, RoundingMode.HALF_UP);
    }
}
