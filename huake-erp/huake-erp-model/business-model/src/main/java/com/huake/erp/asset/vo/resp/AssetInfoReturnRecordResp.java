package com.huake.erp.asset.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 资产档案「归还记录」页签响应（按 asset_id 反查已审批归还明细，一张资产可多次归还故为多条）
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoReturnRecordResp", description = "资产档案归还记录页签响应")
public class AssetInfoReturnRecordResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("归还单id")
    private Long returnOrderId;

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

    @ApiModelProperty("归还人id")
    private Long returnUserId;

    @ApiModelProperty("归还人")
    private String returnUserName;

    @ApiModelProperty("归还人部门名称")
    private String returnDeptName;

    @ApiModelProperty("归还日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date returnDate;

    @ApiModelProperty("接收人")
    private String receiverName;

    @ApiModelProperty("关联领用单号快照")
    private String receiveOrderCode;

    @ApiModelProperty("归还单备注")
    private String remark;

    @ApiModelProperty("归还单更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("归还明细id")
    private Long returnDetailId;

    @ApiModelProperty("对应领用明细id（未关联领用单时为空）")
    private Long receiveDetailId;

    @ApiModelProperty("资产编码快照")
    private String assetCode;

    @ApiModelProperty("资产名称快照")
    private String assetName;

    @ApiModelProperty("规格型号快照")
    private String specModel;

    @ApiModelProperty("归还数量")
    private Integer returnNum;

    @ApiModelProperty("归还位置")
    private String returnPosition;

    @ApiModelProperty("验收结果 1正常 2损坏 3丢失")
    private Integer checkResult;
}
