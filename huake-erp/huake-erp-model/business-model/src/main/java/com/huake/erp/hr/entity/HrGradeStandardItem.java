package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 通用标准入围标准项 (HrGradeStandardItem) 实体类
 *
 * @author lwk
 * @since 2026-06-15
 */
@Getter
@Setter
@EqualsAndHashCode
@TableName("hr_grade_standard_item")
@ApiModel(value = "HrGradeStandardItem对象", description = "通用标准入围标准项表")
public class HrGradeStandardItem implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("standard_id")
    @ApiModelProperty("标准ID")
    private Long standardId;

    @TableField("item_lib_id")
    @ApiModelProperty("入围标准库ID")
    private Long itemLibId;

    @TableField("description")
    @ApiModelProperty("描述")
    private String description;

    @TableField("sort_order")
    @ApiModelProperty("排序")
    private Integer sortOrder;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;

    @ApiModelProperty("标准项名称")
    @TableField(exist = false)
    private String itemName;
}
