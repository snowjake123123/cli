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
 * 资产归还单详情响应（头 + 明细）
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReturnOrderDetailResp", description = "资产归还单详情响应")
public class AssetReturnOrderDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("归还单id")
    private Long returnOrderId;

    @ApiModelProperty("单据编号")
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

    @ApiModelProperty("归还人id")
    private Long returnUserId;

    @ApiModelProperty("归还人姓名")
    private String returnUserName;

    @ApiModelProperty("归还人部门id")
    private Long returnDeptId;

    @ApiModelProperty("归还人部门名称")
    private String returnDeptName;

    @ApiModelProperty("归还日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date returnDate;

    @ApiModelProperty("接收人id")
    private Long receiverId;

    @ApiModelProperty("接收人姓名")
    private String receiverName;

    @ApiModelProperty("关联资产领用单id")
    private Long receiveOrderId;

    @ApiModelProperty("关联领用单号快照")
    private String receiveOrderCode;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("审批状态 0审批中 1审核通过 2驳回 3异常关闭 4未提交 5已取消 7拒绝")
    private Integer flowStatus;

    @ApiModelProperty("审批流模型id")
    private Long instanceId;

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
    private List<AssetReturnDetailResp> details = new ArrayList<>();
}
