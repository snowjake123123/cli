package com.huake.erp.pm.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.util.Date;

/**
 * 委外发料单-基础信息
 *
 * @author heyangyang
 * @since 2025-08-20
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("pm_outsourcing_issue")
@ApiModel(value = "PmOutsourcingIssue对象", description = "委外发料单-基础信息")
public class PmOutsourcingIssue extends BaseModel {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @ApiModelProperty(value = "主键")
    @TableId(value = "issue_id", type = IdType.ASSIGN_ID)
    private Long issueId;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    @Size(max = 64, message = "{Size.PmOutsourcingIssue.billCode}")
    private String billCode;

    /**
     * 单据日期
     */
    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    /**
     * 单据状态 -2 关闭中 -1 冻结中 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废
     */
    @ApiModelProperty(value = "单据状态 -2 关闭中 -1 冻结中 1 未完成 2 执行中 3 已完成 4 已关闭 5 已作废")
    private Integer billStatus;

    /**
     * 审核流程id
     */
    @ApiModelProperty(value = "审核流程id")
    private Long instanceId;

    /**
     * 审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空
     */
    @ApiModelProperty(value = "审核状态：0 待审核 1 审核通过 2 审核驳回 3 异常关闭 4 未提交 5 已取消 6 空")
    private Integer flowStatus;

    /**
     * 冻结状态 0未冻结，1冻结
     */
    @ApiModelProperty(value = "冻结状态 0未冻结，1冻结")
    private Boolean orderFreezeStatus;

    /**
     * 销售订单类型：12-内销订单, 13-出口订单
     */
    @ApiModelProperty(value = "销售订单类型：12-内销订单, 13-出口订单")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer saleType;

    /**
     * 销售订单id
     */
    @ApiModelProperty(value = "销售订单id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long saleId;

    /**
     * 销售订单编号
     */
    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;

    /**
     * 销售订单制单人id
     */
    @ApiModelProperty(value = "销售订单制单人id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long saleCreateBy;

    /**
     * 销售源制单人名称
     */
    @ApiModelProperty(value = "销售源制单人名称")
    private String saleCreateName;

    /**
     * 源单id
     */
    @ApiModelProperty(value = "源单id")
    private Long sourceOrderId;

    /**
     * 源单类型： 7-生产订单, 76-供货计划单, 112-委外订单
     */
    @ApiModelProperty(value = "源单类型： 7-生产订单, 76-供货计划单, 112-委外订单")
    private Integer sourceOrderType;

    /**
     * 源单编号
     */
    @ApiModelProperty(value = "源单编号")
    private String sourceOrderCode;

    /**
     * 源制单人id
     */
    @ApiModelProperty(value = "源制单人id")
    private Long sourceOrderPreparedBy;

    /**
     * 源制单人
     */
    @ApiModelProperty(value = "源制单人")
    private String sourceOrderPreparedName;

    /**
     * 委外部门id
     */
    @ApiModelProperty(value = "委外部门id")
    private Long outsourcingDeptId;

    /**
     * 委外部门名称
     */
    @ApiModelProperty(value = "委外部门名称")
    private String outsourcingDeptName;

    /**
     * 委外单位id
     */
    @ApiModelProperty(value = "委外单位id")
    private Long supplierId;

    /**
     * 委外单位名称
     */
    @ApiModelProperty(value = "委外单位名称")
    private String supplierName;

    /**
     * 订单备注
     */
    @ApiModelProperty(value = "订单备注")
    private String remark;

    /**
     * 出运状态 0 未出运 1 部分出运 2 已出运
     */
    @ApiModelProperty(value = "出运状态 0 未出运 1 部分出运 2 已出运 ")
    private Integer shipmentStatus;

    @ApiModelProperty(value = "发料类型 0 普通发料 1 委外补料")
    private Integer issueType;

    /**
     * 制单人
     */
    @ApiModelProperty(value = "制单人")
    private Long preparedBy;

    /**
     * 制单人名称
     */
    @ApiModelProperty(value = "制单人名称")
    private String preparedName;

    /**
     * 协作人
     */
    @ApiModelProperty(value = "协作人")
    private Long cooperationBy;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;


}
