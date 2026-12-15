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
 * 销售退货单(BizSaleReturnOrder)表实体类
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Data
@TableName(value = "biz_sale_return_order")
@ApiModel(value = "BizSaleReturnOrder", description = "销售退货单")
public class BizSaleReturnOrder implements Serializable {

    @Serial
    private static final long serialVersionUID = -60162168849530391L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "流程ID")
    private Long instanceId;

    @ApiModelProperty(value = "单据编号")
    private String billCode;

    @ApiModelProperty(value = "单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty(value = "单据状态: 1-未完成 2-执行中 3-已完成")
    private Integer billStatus;

    @ApiModelProperty(value = "销售订单ID")
    private Long saleId;

    @ApiModelProperty(value = "销售订单类型")
    private Integer saleType;

    @ApiModelProperty("销售单单据编号")
    private String saleCode;

    @ApiModelProperty("销售单制单人id")
    private Long saleCreateBy;

    @ApiModelProperty("销售单制单人")
    private String saleCreateName;

    @ApiModelProperty(value = "客户ID")
    private Long customerId;

    @ApiModelProperty(value = "原始客户ID")
    private Long originalCustomerId;

    @ApiModelProperty(value = "客户名称")
    private String customerName;

    @ApiModelProperty(value = "客户编码")
    private String customerCode;

    @ApiModelProperty(value = "联系人ID")
    private Long contactId;

    @ApiModelProperty(value = "联系人名称")
    private String contactName;

    @ApiModelProperty(value = "源单ID")
    private Long sourceBillId;

    @ApiModelProperty(value = "是否赠品订单")
    private Boolean isGiveaway;

    @ApiModelProperty(value = "源单类型40-售后服务单")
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

    @ApiModelProperty(value = "入库状态")
    private Integer entryStatus;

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

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "是否已删除 true-已删除 false-未删除")
    private Boolean deleteFlag;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;
}
