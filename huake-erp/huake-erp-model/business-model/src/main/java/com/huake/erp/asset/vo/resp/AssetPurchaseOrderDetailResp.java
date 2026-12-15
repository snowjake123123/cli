package com.huake.erp.asset.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 资产采购单详情响应（头 + 明细 + 单个采购附件回显）
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetPurchaseOrderDetailResp", description = "资产采购单详情响应")
public class AssetPurchaseOrderDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("采购单id")
    private Long purchaseOrderId;

    @ApiModelProperty("采购单号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人姓名")
    private String preparedName;

    @ApiModelProperty("制单人部门id")
    private Long preparedDeptId;

    @ApiModelProperty("制单人部门名称")
    private String preparedDeptName;

    @ApiModelProperty("需求人id")
    private Long requireUserId;

    @ApiModelProperty("需求人姓名")
    private String requireUserName;

    @ApiModelProperty("需求人部门id")
    private Long requireDeptId;

    @ApiModelProperty("需求人部门名称")
    private String requireDeptName;

    @ApiModelProperty("期望到货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectArrivalDate;

    @ApiModelProperty("订单总额")
    private BigDecimal totalAmount;

    @ApiModelProperty("供应商id")
    private Long supplierId;

    @ApiModelProperty("供应商名称")
    private String supplierName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系方式")
    private String contactPhone;

    @ApiModelProperty("采购渠道 1电子商城 2实体渠道 3其他")
    private Integer purchaseChannel;

    @ApiModelProperty("采购方式 1公开招标 2邀请招标 3询比 4竞价 5谈判 6直接采购")
    private Integer purchaseMethod;

    @ApiModelProperty("紧急程度 1正常 2加急 3非常紧急")
    private Integer urgency;

    @ApiModelProperty("入库状态 0未入库 1部分入库 2全部入库（只读回写）")
    private Integer entryStatus;

    @ApiModelProperty("审批状态 0审批中 1审核通过 2驳回 3异常关闭 4未提交 5已取消 7拒绝")
    private Integer flowStatus;

    @ApiModelProperty("审批流模型id")
    private Long instanceId;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建人id")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("明细行集合")
    private List<AssetPurchaseDetailResp> details = new ArrayList<>();

    @ApiModelProperty("采购附件（objType=205），无附件为 null")
    private BizFileResp contractFileResp;
}
