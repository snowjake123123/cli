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
 * 资产档案「入库记录」页签响应（实时 join 入库单，一物一卡故最多 1 条）
 * <p>
 * 头表字段来自 asset_entry_order；行级字段来自该资产的来源入库明细；
 * SN 取该件自身的快照（asset_info_purchase）。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoEntryRecordResp", description = "资产档案入库记录页签响应")
public class AssetInfoEntryRecordResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("来源资产入库单id")
    private Long entryId;

    @ApiModelProperty("入库单号")
    private String billCode;

    @ApiModelProperty("入库单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("审批状态 0审批中 1审核通过 2审核驳回 3异常关闭 4未提交 5已取消 7拒绝")
    private Integer flowStatus;

    @ApiModelProperty("入库类型 1采购入库 2调拨入库 3盘盈入库 4捐赠入库")
    private Integer entryType;

    @ApiModelProperty("入库类型名称")
    private String entryTypeName;

    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("购置日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date purchaseDate;

    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人姓名")
    private String preparedName;

    @ApiModelProperty("制单人部门id")
    private Long preparedDeptId;

    @ApiModelProperty("制单人部门名称")
    private String preparedDeptName;

    @ApiModelProperty("验收人id")
    private Long acceptUserId;

    @ApiModelProperty("验收人姓名")
    private String acceptUserName;

    @ApiModelProperty("验收人部门id")
    private Long acceptDeptId;

    @ApiModelProperty("验收人部门名称")
    private String acceptDeptName;

    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("源单id（采购入库=资产采购单id）")
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty("源单类型 194资产采购单")
    private Integer sourceBillType;

    @ApiModelProperty("拆单来源入库单id")
    private Long splitFromEntryId;

    @ApiModelProperty("入库单备注")
    private String remark;

    @ApiModelProperty("入库单更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("来源入库明细id")
    private Long entryDetailId;

    @ApiModelProperty("入库明细资产名称")
    private String entryAssetName;

    @ApiModelProperty("入库明细规格型号")
    private String entrySpecModel;

    @ApiModelProperty("入库数量（本行的件数，非本资产件数）")
    private Integer qty;

    @ApiModelProperty("计量单位")
    private String meterUnitName;

    @ApiModelProperty("单价（入库明细）")
    private BigDecimal price;

    @ApiModelProperty("入库总金额（入库明细）")
    private BigDecimal totalAmount;

    @ApiModelProperty("存放地点（入库明细带出）")
    private String location;

    @ApiModelProperty("本件SN（无SN时为 null）")
    private String sn;
}
