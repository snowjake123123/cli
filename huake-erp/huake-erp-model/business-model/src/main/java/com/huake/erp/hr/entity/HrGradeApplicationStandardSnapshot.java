package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 职级申请标准快照（关联表，不继承BaseModel）
 * 申请提交时快照目标职级的关键维度，评估时使用固定数据
 *
 * @author lwk
 * @since 2026-07-02
 */
@Data
@TableName("hr_grade_application_standard_snapshot")
@ApiModel(value = "HrGradeApplicationStandardSnapshot对象", description = "职级申请标准快照")
public class HrGradeApplicationStandardSnapshot implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("application_id")
    @ApiModelProperty("申请ID")
    private Long applicationId;

    @TableField("source")
    @ApiModelProperty("来源：1-通用标准，2-岗位标准")
    private Integer source;

    @TableField("item_id")
    @ApiModelProperty("入围标准项/关键维度的主键ID")
    private Long itemId;

    @TableField("standard_id")
    @ApiModelProperty("通用标准/岗位标准的ID")
    private Long standardId;

    @TableField("lib_id")
    @ApiModelProperty("标准库ID")
    private Long libId;

    @TableField("item_name")
    @ApiModelProperty("维度/标准项名称")
    private String itemName;

    @TableField("description")
    @ApiModelProperty("标准描述")
    private String description;

    @TableField("weight")
    @ApiModelProperty("权重")
    private Integer weight;

    @TableField("case_description")
    @ApiModelProperty("案例说明")
    private String caseDescription;

    @TableField("sort_order")
    @ApiModelProperty("排序")
    private Integer sortOrder;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
