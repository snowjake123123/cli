package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 单次导入批次的外部人员映射审计。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName("hr_att_import_mapping")
@ApiModel("考勤导入人员映射")
public class HrAttImportMapping implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty(value = "创建人ID", hidden = true)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    private Date createTime;

    @ApiModelProperty(value = "修改人ID", hidden = true)
    private Long updateBy;

    @ApiModelProperty(value = "修改时间", hidden = true)
    private Date updateTime;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;

    @Serial
    private static final long serialVersionUID = 1L;
    @ApiModelProperty("导入批次ID（hr_att_import_batch.id）")
    private Long batchId;
    @ApiModelProperty("Excel人员姓名或发起人姓名")
    private String externalEmployeeName;
    @ApiModelProperty("Excel工号")
    private String externalJobNumber;
    @ApiModelProperty("映射状态：1已匹配 2待确认 3已忽略")
    private Integer mappingStatus;
    @ApiModelProperty("映射方式：1自动 2手动 3忽略")
    private Integer mappingMethod;
    /**
     * 本批匹配的当前组织员工档案ID，不使用外部工号作为系统ID。
     */
    @ApiModelProperty("匹配的系统员工档案ID")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long employeeId;
    /**
     * 映射员工的组织用户ID。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long userId;
    /**
     * 匹配员工的系统工号快照。
     */
    @ApiModelProperty("匹配的系统员工工号快照")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String employeeNo;
    /**
     * 匹配员工的系统姓名快照。
     */
    @ApiModelProperty("匹配的系统员工姓名快照")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String employeeName;
    /**
     * 匹配员工的任职状态快照，3表示已离职，不限制历史导入。
     */
    @ApiModelProperty("匹配的系统员工状态快照，3表示已离职")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer employeeStatus;
    @ApiModelProperty("关联数据行数")
    private Integer rowCount;
    @ApiModelProperty("映射确认操作人ID")
    private Long operateBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("映射确认时间")
    private Date operateTime;
}
