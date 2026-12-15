package com.huake.erp.hr.entity;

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
 * HR模块通用操作记录 (HrOperationRecord) 实体类
 *
 * @author lwk
 * @since 2026-05-29
 */
@Getter
@Setter
@TableName("hr_operation_record")
@ApiModel(value = "HrOperationRecord对象", description = "HR模块通用操作记录表")
public class HrOperationRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("记录id")
    private Long id;

    @TableField("module_id")
    @ApiModelProperty("业务主键ID(例如岗位ID、职级ID、通道ID等)")
    private Long moduleId;

    @TableField("module_code")
    @ApiModelProperty("业务编码(用于辅助展示，如职级编码、岗位编码)")
    private String moduleCode;

    @TableField("module_type")
    @ApiModelProperty("业务分类枚举(如 CHANNEL:通道, LEVEL:职级, POST_SEQ:序列, POST:岗位)")
    private String moduleType;

    @TableField("operation_id")
    @ApiModelProperty("操作人id")
    private Long operationId;

    @TableField("operation_name")
    @ApiModelProperty("操作人名称")
    private String operationName;

    @TableField("type_value")
    @ApiModelProperty("操作类型数值(对应OperateTypeEnum)")
    private Integer typeValue;

    @TableField("type")
    @ApiModelProperty("操作类型(对应OperateTypeEnum的描述，如新增、修改、删除)")
    private String type;

    @TableField("reason")
    @ApiModelProperty("操作原因/备注")
    private String reason;

    @TableField("operation_time")
    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operationTime;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("tenant_id")
    @ApiModelProperty("租户id")
    private Long tenantId;
}
