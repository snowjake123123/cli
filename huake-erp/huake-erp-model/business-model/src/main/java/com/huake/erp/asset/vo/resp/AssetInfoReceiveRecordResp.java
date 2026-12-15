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
 * 资产档案「领用记录」页签响应（按 asset_id 反查已审批领用明细，一张资产可多次领用故为多条）
 * <p>
 * 只查 {@code flow_status=1} 的单据：未提交/审批中的领用单还没改档案状态，列进记录会让用户以为已经领走。
 * 实际归还日期取该领用明细下已审批归还行的最大归还日期，尚未归还时为 null。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoReceiveRecordResp", description = "资产档案领用记录页签响应")
public class AssetInfoReceiveRecordResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("资产档案id")
    private Long assetId;

    @ApiModelProperty("领用单id")
    private Long receiveOrderId;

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

    @ApiModelProperty("领用人id")
    private Long receiveUserId;

    @ApiModelProperty("领用人")
    private String receiveUserName;

    @ApiModelProperty("领用人部门名称")
    private String receiveDeptName;

    @ApiModelProperty("领用日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    @ApiModelProperty("使用人")
    private String useUserName;

    @ApiModelProperty("使用人部门名称")
    private String useDeptName;

    @ApiModelProperty("预计归还日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date expectReturnDate;

    @ApiModelProperty("实际归还日期（该明细已审批归还行的最大归还日期，未归还为 null）")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualReturnDate;

    @ApiModelProperty("领用原因")
    private String receiveReason;

    @ApiModelProperty("领用单备注")
    private String remark;

    @ApiModelProperty("领用单更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("领用明细id")
    private Long receiveDetailId;

    @ApiModelProperty("资产编码快照")
    private String assetCode;

    @ApiModelProperty("资产名称快照")
    private String assetName;

    @ApiModelProperty("规格型号快照")
    private String specModel;

    @ApiModelProperty("领用数量")
    private Integer receiveNum;

    @ApiModelProperty("累计已归还数量")
    private Integer returnedNum;

    @ApiModelProperty("存放地点")
    private String location;
}
