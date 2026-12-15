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
import java.util.Date;

/**
 * 职级档案从表（职级关联信息）
 *
 * @author lwk
 * @since 2026-06-24
 */
@Getter
@Setter
@EqualsAndHashCode
@TableName("hr_grade_archive_level")
@ApiModel(value = "HrGradeArchiveLevel对象", description = "职级档案从表")
public class HrGradeArchiveLevel implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @TableField("archive_id")
    @ApiModelProperty("档案ID（关联主表）")
    private Long archiveId;

    @TableField("level_id")
    @ApiModelProperty("职级ID")
    private Long levelId;

    @TableField("is_primary")
    @ApiModelProperty("是否主职级：1-是，0-否")
    private Integer isPrimary;

    @TableField("effective_date")
    @ApiModelProperty("生效日期")
    private Date effectiveDate;

    @TableField("sort_order")
    @ApiModelProperty("排序值")
    private Integer sortOrder;

    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
