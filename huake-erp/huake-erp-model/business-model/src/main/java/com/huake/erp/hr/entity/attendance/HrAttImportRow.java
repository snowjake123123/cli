package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.huake.erp.hr.typehandler.HrAttBusinessDateTypeHandler;
import com.huake.erp.hr.typehandler.HrAttLocalDateTimeTypeHandler;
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
 * 导入来源行的解析、映射、冲突及最终结果记录。
 *
 * @author lwk
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName(value = "hr_att_import_row", autoResultMap = true)
@ApiModel("考勤导入行记录")
public class HrAttImportRow implements Serializable {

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
    @ApiModelProperty("导入文件表ID（hr_att_import_file.id）")
    private Long importFileId;
    @ApiModelProperty("人员映射表ID（hr_att_import_mapping.id）")
    private Long mappingId;
    @ApiModelProperty("Excel来源行号")
    private Integer sourceRowNo;
    @ApiModelProperty("Excel人员姓名或发起人姓名")
    private String externalEmployeeName;
    @ApiModelProperty("Excel工号")
    private String externalJobNumber;
    /**
     * 本批匹配的当前组织员工档案ID，不使用外部工号作为系统ID。
     */
    @ApiModelProperty("匹配的系统员工档案ID")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long employeeId;
    /**
     * 映射员工的组织用户ID，不等同于员工档案ID。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long userId;
    /**
     * 匹配员工的系统姓名快照。
     */
    @ApiModelProperty("匹配的系统员工姓名快照")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String employeeName;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("标准化业务日期")
    @TableField(typeHandler = HrAttBusinessDateTypeHandler.class)
    private Date businessDate;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("标准化开始时间")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date startTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("标准化结束时间")
    @TableField(typeHandler = HrAttLocalDateTimeTypeHandler.class)
    private Date endTime;
    @ApiModelProperty("批次内重复标识：0否 1是；仅在同一批次内比对，不跨批次判断")
    private Integer duplicateFlag;
    /**
     * 人员选择与日期忽略分别保存，日期自动忽略始终优先。
     */
    @ApiModelProperty("人员处理：1匹配 2人员忽略；日期自动忽略优先")
    private Integer personnelAction;
    /**
     * 该来源行是否存在已落账目标，不作为前端冲突选择标识。
     */
    @ApiModelProperty("该来源行存在已落账目标：0否 1是，仅用于服务端自动覆盖")
    private Integer conflictFlag;
    /**
     * 服务端自动覆盖标记，保留旧批次的忽略决策值以便审计。
     */
    @ApiModelProperty("服务端处理：2自动覆盖钉钉历史，无目标时NULL；1仅保留旧批次历史含义")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer conflictAction;
    /**
     * 当前冲突集合是否全部允许覆盖。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Boolean canOverwrite;
    /**
     * 服务端保存的当前覆盖目标，落账锁内重新查询，不由前端提交。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String conflictTargetsJson;
    /**
     * 本来源行成功写入的日结果或申请ID。
     */
    private Long targetId;
    @ApiModelProperty("行处理状态：1已解析 2待映射 3待确认 4待导入 5处理中 6已完成")
    private Integer rowStatus;
    @ApiModelProperty("行结果分类：1成功 2失败 3异常 4忽略")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer resultType;
    @ApiModelProperty("行处理结果原因")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String resultReason;
    /**
     * 内部处理原因编码，允许映射变更后重新校验可修正的映射冲突。
     */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String resultCode;
    @ApiModelProperty("来源行原始数据JSON")
    private String originalDataJson;
    @ApiModelProperty("标准化数据JSON")
    private String normalizedDataJson;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("处理完成时间")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Date processedTime;
}
