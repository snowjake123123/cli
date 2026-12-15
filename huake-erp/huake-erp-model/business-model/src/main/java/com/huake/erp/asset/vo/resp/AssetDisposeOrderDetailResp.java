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
 * 资产处置单详情响应（头 + 明细 + 处置附件回显）
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetDisposeOrderDetailResp", description = "资产处置单详情响应")
public class AssetDisposeOrderDetailResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("处置单id")
    private Long disposeOrderId;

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

    @ApiModelProperty("处置日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date disposeDate;

    @ApiModelProperty("执行人id")
    private Long execUserId;

    @ApiModelProperty("执行人姓名")
    private String execUserName;

    @ApiModelProperty("处置总额=Σ明细处置金额（服务端重算，只读）")
    private BigDecimal totalAmount;

    @ApiModelProperty("累计已收金额（其他收款单审核后按源单全量重算回写）")
    private BigDecimal receivedAmount;

    @ApiModelProperty("收款状态 0未收款 1部分收款 2全部收款")
    private Integer settleStatus;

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
    private List<AssetDisposeDetailResp> details = new ArrayList<>();

    @ApiModelProperty("处置附件（objType=208），无附件为空集合")
    private List<BizFileResp> fileList = new ArrayList<>();
}
