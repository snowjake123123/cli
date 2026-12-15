package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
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
 * 考勤导入批次及结果统计。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName("hr_att_import_batch")
@ApiModel("考勤导入批次")
public class HrAttImportBatch implements Serializable {

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 上传创建时由系统统一填充的审计创建人。
     */
    @ApiModelProperty(value = "创建人ID", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    /**
     * 上传创建时间，由系统统一填充。
     */
    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Date createTime;

    /**
     * 最近操作人，创建时即填充。
     */
    @ApiModelProperty(value = "修改人ID", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    /**
     * 最近修改时间，创建时即填充，过期判断优先使用此值。
     */
    @ApiModelProperty(value = "修改时间", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @ApiModelProperty(value = "组织ID", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "租户ID", hidden = true)
    private Long tenantId;

    @Serial
    private static final long serialVersionUID = 1L;
    @ApiModelProperty("导入批次编码")
    private String batchNo;
    @ApiModelProperty("导入来源：1钉钉 2久火模板")
    private Integer sourceType;
    @ApiModelProperty("单批次数据类型：1每日统计 2请假 3加班 4出差 5外出")
    private Integer attendanceType;
    @ApiModelProperty("批次状态：1解析中 2待映射 3待确认 4导入中 5成功 6部分成功 7失败")
    private Integer status;
    @ApiModelProperty("导入文件数量")
    private Integer fileCount;
    @ApiModelProperty("总数据行数")
    private Integer totalRows;
    @ApiModelProperty("计划导入行数")
    private Integer plannedRows;
    @ApiModelProperty("按人员映射决策忽略的数据行数")
    private Integer personnelIgnoredRows;
    /**
     * 用户选择忽略冲突的来源行数，属于总忽略行数的子集。
     */
    @ApiModelProperty("按冲突处理决策忽略的数据行数")
    private Integer conflictIgnoreRows;
    @ApiModelProperty("按冲突处理决策覆盖写入的数据行数")
    private Integer overwriteRows;
    @ApiModelProperty("成功行数：新增写入或覆盖更新后写入成功")
    private Integer successRows;
    @ApiModelProperty("导入失败行数")
    private Integer failedRows;
    @ApiModelProperty("导入结果为异常的数据行数")
    private Integer exceptionRows;
    @ApiModelProperty("按规则或处理决策忽略的数据行数")
    private Integer ignoredRows;
    /**
     * 上传创建时记录上传用户，确认后更新为实际确认导入的用户。
     */
    @ApiModelProperty("导入操作人ID，上传时记上传人，确认时更新为确认人")
    private Long importBy;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("开始导入时间")
    private Date importTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("完成时间")
    private Date completeTime;
}
