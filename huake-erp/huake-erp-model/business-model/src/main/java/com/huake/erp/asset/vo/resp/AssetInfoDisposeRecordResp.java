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
 * 资产档案「处置记录」页签响应（按 asset_id 反查已审批处置明细，一张资产最多被处置一次，历史可多条）
 * <p>
 * 原值/净值/残值是制单时点快照，故处置记录里的金额与该资产当前财务信息可能不同，属预期而非脏数据。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoDisposeRecordResp", description = "资产档案处置记录页签响应")
public class AssetInfoDisposeRecordResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("处置单id")
    private Long disposeOrderId;

    @ApiModelProperty("单据编号")
    private String billCode;

    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("审批状态（记录页签只回审核通过=1）")
    private Integer flowStatus;

    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人姓名")
    private String preparedName;

    @ApiModelProperty("制单人部门id")
    private Long preparedDeptId;

    @ApiModelProperty("制单人部门名称")
    private String preparedDeptName;

    @ApiModelProperty("处置日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date disposeDate;

    @ApiModelProperty("执行人")
    private String execUserName;

    @ApiModelProperty("处置总额")
    private BigDecimal totalAmount;

    @ApiModelProperty("累计已收金额")
    private BigDecimal receivedAmount;

    @ApiModelProperty("收款状态 0未收款 1部分收款 2全部收款")
    private Integer settleStatus;

    @ApiModelProperty("处置单备注")
    private String remark;

    @ApiModelProperty("处置单更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("处置明细id")
    private Long disposeDetailId;

    @ApiModelProperty("资产编码快照")
    private String assetCode;

    @ApiModelProperty("资产名称快照")
    private String assetName;

    @ApiModelProperty("规格型号快照")
    private String specModel;

    @ApiModelProperty("存放地点快照")
    private String location;

    @ApiModelProperty("原值快照")
    private BigDecimal originalValue;

    @ApiModelProperty("净值快照")
    private BigDecimal netValue;

    @ApiModelProperty("残值快照")
    private BigDecimal residualValue;

    @ApiModelProperty("处置金额")
    private BigDecimal disposeAmount;

    @ApiModelProperty("盈亏金额=处置金额−净值（制单时前端传入）")
    private BigDecimal profitLossAmount;

    @ApiModelProperty("处置方式 1报废 2调拨 3出售 4捐赠 5投资出租 6置换")
    private Integer disposeMethod;

    @ApiModelProperty("处置原因 1长期闲置 2资产老化 3资产报废 4其他")
    private Integer disposeReason;

    @ApiModelProperty("处置明细备注")
    private String detailRemark;
}
