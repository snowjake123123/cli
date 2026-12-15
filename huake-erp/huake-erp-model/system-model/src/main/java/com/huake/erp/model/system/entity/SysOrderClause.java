package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.InsertGroup;
import com.huake.erp.model.base.validation.SubmitGroup;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.io.Serial;

/**
 * 订单条款信息表(SysOrderClause)实体类
 *
 * @author kimi
 * @since 2022-11-16
 */

@Setter
@Getter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName(value = "sys_order_clause")
@ApiModel(value = "SysOrderClause", description = "订单条款信息实体")
public class SysOrderClause extends BaseModel {

    @Serial
    private static final long serialVersionUID = -35110962145296508L;
    /**
     * 订单条款id
     */
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysOrderClause.clauseId}")
    @ApiModelProperty("订单条款id")
    @TableId(value = "clause_id", type = IdType.ASSIGN_ID)
    private Long clauseId;
    /**
     * 审核流程id
     */
    @ApiModelProperty(value = "审核流程id")
    @NotNull(groups = SubmitGroup.class, message = "{NotNull.SysOrderClause.instanceId}")
    private Long instanceId;
    /**
     * 订单条款编号
     */
    @ApiModelProperty("订单条款编号")
    @TableField(value = "clause_code")
    private String clauseCode;
    /**
     * 订单条款名称
     */
    @NotBlank(groups = {InsertGroup.class}, message = "{NotBlank.SysOrderClause.clauseName}")
    @Size(message = "{Size.SysOrderClause.clauseName}", max = 60)
    @ApiModelProperty("订单条款名称")
    @TableField(value = "clause_name")
    private String clauseName;
    /**
     * 订单条款类型：1销售订单、2采购订单、3生产订单、4质量订单
     */
    @NotNull(message = "{NotNull.SysOrderClause.clauseType}")
    @ApiModelProperty("订单条款类型")
    @TableField(value = "clause_type")
    private Integer clauseType;
    /**
     * 订单条款状态 0启用1禁用
     */
    @ApiModelProperty("订单条款状态")
    @TableField(value = "clause_status")
    private Integer clauseStatus;

    /**
     * 条款内容
     */
    @NotBlank(message = "{NotBlank.SysOrderClause.clauseContent}")
    @ApiModelProperty("订单条款内容")
    @TableField(value = "clause_content")
    private String clauseContent;

    /**
     * 备注
     */
    @ApiModelProperty("备注")
    @TableField("remarks")
    private String remarks;
    /**
     * 所属组织id
     */
    @ApiModelProperty("所属组织id")
    private Long orgId;

}

