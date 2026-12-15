package com.huake.erp.asset.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 资产档案「采购记录」页签响应（实时 join 采购单，一物一卡故最多 1 条）
 * <p>
 * 头表字段来自 asset_purchase_order；行级字段来自该资产对应入库明细回溯到的采购明细；
 * SN 与购置日期取该件自身的快照（asset_info_purchase）。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoPurchaseRecordResp", description = "资产档案采购记录页签响应")
public class AssetInfoPurchaseRecordResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("来源资产采购单id")
    private Long purchaseOrderId;

    @ApiModelProperty("采购单号")
    private String billCode;

    @ApiModelProperty("采购单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("审批状态 0审批中 1审核通过 2审核驳回 3异常关闭 4未提交 5已取消 7拒绝")
    private Integer flowStatus;

    @ApiModelProperty("入库状态 0未入库 1部分入库 2全部入库")
    private Integer entryStatus;

    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人姓名")
    private String preparedName;

    @ApiModelProperty("制单人部门id")
    private Long preparedDeptId;

    @ApiModelProperty("制单人部门名称")
    private String preparedDeptName;

    @ApiModelProperty("需求人姓名")
    private String requireUserName;

    @ApiModelProperty("需求部门名称")
    private String requireDeptName;

    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("采购渠道 1电子商城 2实体渠道 3其他")
    private Integer purchaseChannel;

    @ApiModelProperty("采购方式 1公开招标 2邀请招标 3询比 4竞价 5谈判 6直接采购")
    private Integer purchaseMethod;

    @ApiModelProperty("紧急程度 1正常 2加急 3非常紧急")
    private Integer urgency;

    @ApiModelProperty("采购单整单金额")
    private BigDecimal totalAmount;

    @ApiModelProperty("期望到货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectArrivalDate;

    @ApiModelProperty("采购单备注")
    private String remark;

    @ApiModelProperty("采购单更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("对应采购明细id（资产未经采购入库时为 null）")
    private Long purchaseDetailId;

    @ApiModelProperty("采购明细资产名称")
    private String purchaseAssetName;

    @ApiModelProperty("采购明细规格型号")
    private String purchaseSpecModel;

    @ApiModelProperty("采购数量")
    private Integer purchaseNum;

    @ApiModelProperty("已入库数量")
    private Integer enteredNum;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("采购单价（采购明细）")
    private BigDecimal purchasePrice;

    @ApiModelProperty("采购金额（采购明细）")
    private BigDecimal purchaseAmount;

    @ApiModelProperty("本件SN（无SN时为 null）")
    private String sn;

    @ApiModelProperty("本件购置日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date purchaseDate;
}
