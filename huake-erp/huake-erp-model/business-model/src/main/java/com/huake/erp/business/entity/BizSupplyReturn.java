package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 采购/生产-退货单(BizSupplyReturn)表实体类
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@TableName(value = "biz_supply_return")
@ApiModel(value = "BizSupplyReturn", description = "采购/生产-退货单")
public class BizSupplyReturn implements Serializable {
    @Serial
    private static final long serialVersionUID = 878015254637765230L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "流程ID")
    private Long instanceId;

    @ApiModelProperty(value = "单据类型 42-采购退货单 43-生产退货单")
    private Integer billType;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据状态: 1-未完成 2-执行中 3-已完成")
    private Integer billStatus;

    @ApiModelProperty(value = "退货联系人ID")
    private Long contactId;

    @ApiModelProperty(value = "退货联系人名称")
    private String contactName;

    @ApiModelProperty(value = "退货电话")
    private String returnPhone;

    @ApiModelProperty(value = "退货地址")
    private String returnAddress;

    @ApiModelProperty(value = "部门ID")
    private Long deptId;

    @ApiModelProperty(value = "部门名称")
    private String deptName;

    @ApiModelProperty(value = "供货商id")
    private Long supplierId;

    @ApiModelProperty(value = "供货商编码")
    private String supplierCode;

    @ApiModelProperty(value = "供货商名称")
    private String supplierName;

    @ApiModelProperty(value = "源单ID")
    private Long sourceBillId;

    @ApiModelProperty(value = "源单类型 3-采购订单 7-生产任务单")
    private Integer sourceBillType;

    @ApiModelProperty(value = "源单类型名称")
    private String sourceBillTypeName;

    @ApiModelProperty(value = "源单编号")
    private String sourceBillCode;

    @ApiModelProperty(value = "源制单人ID")
    private Long sourceCreateBy;

    @ApiModelProperty(value = "源制单人名称")
    private String sourceCreateName;

    @ApiModelProperty(value = "审核状态")
    private Integer flowState;

    @ApiModelProperty(value = "出库状态 1-未出库 3-已出库")
    private Integer outboundStatus;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "制单人id")
    private Long createBy;

    @ApiModelProperty(value = "制单人名称")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人")
    private Long updateBy;

    @ApiModelProperty(value = "更新人名称")
    private String updateName;

    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty(value = "是否已删除 true-已删除 false-未删除")
    private Boolean deleteFlag;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @ApiModelProperty(value = "币别id")
    private Long currencyId;

    @ApiModelProperty(value = "币别")
    private String currencyName;
}

