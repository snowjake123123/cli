package com.huake.erp.model.edm.entity.exhibition;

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
import java.math.BigDecimal;
import java.util.Date;

/**
 * 参展计划主表。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("marketing_exhibition_plan")
@ApiModel(description = "参展计划主表")
public class MarketingExhibitionPlan extends BaseModel {

    @Serial
    private static final long serialVersionUID = 5514468020921428859L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("计划编号")
    private String planCode;

    @ApiModelProperty("计划名称")
    private String planName;

    @ApiModelProperty("展会ID")
    private Long exhibitionId;

    @ApiModelProperty("展会名称快照")
    @TableField(exist = false)
    private String exhibitionName;

    @ApiModelProperty("届次ID")
    private Long exhibitionSessionId;

    @ApiModelProperty("届次名称快照")
    @TableField(exist = false)
    private String sessionName;

    @ApiModelProperty("展会类别ID")
    @TableField(exist = false)
    private Long categoryId;

    @ApiModelProperty("展会类别名称")
    @TableField(exist = false)
    private String categoryName;

    @ApiModelProperty("计划状态")
    private Integer planStatus;

    @ApiModelProperty("审批状态")
    private Integer approvalStatus;

    @ApiModelProperty("流程实例ID")
    private Long instanceId;

    @ApiModelProperty("负责人ID")
    private Long ownerUserId;

    @ApiModelProperty("负责人名称")
    private String ownerUserName;

    @ApiModelProperty("负责人部门ID")
    private Long ownerDeptId;

    @ApiModelProperty("负责人部门名称")
    private String ownerDeptName;

    @ApiModelProperty("出发日期")
    private Date departureDate;

    @ApiModelProperty("返回日期")
    private Date returnDate;

    @ApiModelProperty("计划目标")
    private String planGoal;

    @ApiModelProperty("展位号")
    private String boothNo;

    @ApiModelProperty("展位数量/面积")
    private String boothScale;

    @ApiModelProperty("参展类型ID")
    private Long exhibitTypeId;

    @ApiModelProperty("参展类型名称")
    private String exhibitTypeName;

    @ApiModelProperty("预算合计")
    private BigDecimal totalBudgetAmount;

    @ApiModelProperty("预算合计币种")
    private String totalBudgetCurrency;

    @ApiModelProperty("提交人")
    private Long submitBy;

    @ApiModelProperty("提交时间")
    private Date submitTime;

    @ApiModelProperty("乐观锁版本")
    private Integer version;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("创建人姓名")
    private String createName;
}
