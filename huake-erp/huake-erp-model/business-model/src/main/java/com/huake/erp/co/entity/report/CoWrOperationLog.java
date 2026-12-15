package com.huake.erp.co.entity.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 工作报告中心-操作日志（只读不可删改）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_operation_log")
@ApiModel(value = "CoWrOperationLog对象", description = "工作报告中心-操作日志")
@Setter
@Getter
public class CoWrOperationLog extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日志ID
     */
    @TableId(value = "log_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("日志ID")
    private Long logId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 操作人ID
     */
    @ApiModelProperty("操作人ID")
    private Long operatorId;

    /**
     * 操作人姓名
     */
    @ApiModelProperty("操作人姓名")
    private String operatorName;

    /**
     * 对象类型：1规则 2模板 3报告
     */
    @ApiModelProperty("对象类型 1规则 2模板 3报告")
    private Integer objectType;

    /**
     * 对象ID
     */
    @ApiModelProperty("对象ID")
    private Long objectId;

    /**
     * 对象名称
     */
    @ApiModelProperty("对象名称")
    private String objectName;

    /**
     * 动作：新增/修改/启用/停用/删除/归档/解除归档
     */
    @ApiModelProperty("动作")
    private String action;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remark;

    /**
     * 创建人姓名
     */
    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;
}
