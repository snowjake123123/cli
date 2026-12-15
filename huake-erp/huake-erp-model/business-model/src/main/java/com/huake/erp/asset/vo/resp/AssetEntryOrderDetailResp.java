package com.huake.erp.asset.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 资产入库单详情响应（头 + 明细）
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetEntryOrderDetailResp", description = "资产入库单详情响应")
public class AssetEntryOrderDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("入库单id")
    private Long entryId;

    @ApiModelProperty("入库单号")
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

    @ApiModelProperty("验收人id")
    private Long acceptUserId;

    @ApiModelProperty("验收人姓名")
    private String acceptUserName;

    @ApiModelProperty("验收人部门id")
    private Long acceptDeptId;

    @ApiModelProperty("验收人部门名称")
    private String acceptDeptName;

    @ApiModelProperty("源单id（采购入库=采购单id）")
    private Long sourceBillId;

    @ApiModelProperty("源单编号")
    private String sourceBillCode;

    @ApiModelProperty("源单类型 194=资产采购单")
    private Integer sourceBillType;

    @ApiModelProperty("拆单来源入库单id")
    private Long splitFromEntryId;

    @ApiModelProperty("供货商id")
    private Long supplierId;

    @ApiModelProperty("供货商名称")
    private String supplierName;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系方式")
    private String contactPhone;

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
    private List<AssetEntryDetailResp> details = new ArrayList<>();
}
