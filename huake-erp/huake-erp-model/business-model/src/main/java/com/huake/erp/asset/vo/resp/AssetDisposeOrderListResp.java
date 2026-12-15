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
 * 资产处置单列表响应
 * <p>
 * 字段名与 {@code asset:dispose:page:list} 的 field_code 一一对应（前端按 field_code 绑定列）；
 * 处置方式/原因是明细列，值为整单明细去重后的中文名，英文逗号分隔，由 Service 批量装配。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetDisposeOrderListResp", description = "资产处置单列表响应")
public class AssetDisposeOrderListResp implements Serializable {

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

    @ApiModelProperty("制单人")
    private String preparedName;

    @ApiModelProperty("制单人部门名称")
    private String preparedDeptName;

    @ApiModelProperty("处置日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date disposeDate;

    @ApiModelProperty("执行人id")
    private Long execUserId;

    @ApiModelProperty("执行人")
    private String execUserName;

    @ApiModelProperty("处置方式聚合，去重中文名英文逗号分隔")
    private String disposeMethod;

    @ApiModelProperty("处置原因聚合，去重中文名英文逗号分隔")
    private String disposeReason;

    @ApiModelProperty("处置金额（=Σ明细处置金额，只读）")
    private BigDecimal totalAmount;

    @ApiModelProperty("明细资产名称聚合，英文逗号分隔")
    private String assetNames;

    @ApiModelProperty("审批状态 0审批中 1审核通过 2驳回 3异常关闭 4未提交 5已取消 7拒绝")
    private Integer flowStatus;

    @ApiModelProperty("收款状态 0未收款 1部分收款 2全部收款（其他收款单审核后回写）")
    private Integer settleStatus;

    @ApiModelProperty("累计已收金额（其他收款单审核后回写）")
    private BigDecimal receivedAmount;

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
}
