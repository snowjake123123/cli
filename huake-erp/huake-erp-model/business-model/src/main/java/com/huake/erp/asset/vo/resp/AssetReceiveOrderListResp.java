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
 * 资产领用单列表响应
 * <p>
 * 列集合与 {@code asset:receive:page:list} 字段方案一一对应；id 列随名称列一起返回，
 * 供前端跳转详情与漏斗回显勾选值，明细资产名称聚合由 Service 批量装配。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReceiveOrderListResp", description = "资产领用单列表响应")
public class AssetReceiveOrderListResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("领用单id")
    private Long receiveOrderId;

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

    @ApiModelProperty("领用人id")
    private Long receiveUserId;

    @ApiModelProperty("领用人")
    private String receiveUserName;

    @ApiModelProperty("领用人部门id")
    private Long receiveDeptId;

    @ApiModelProperty("领用人部门名称")
    private String receiveDeptName;

    @ApiModelProperty("领用日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date receiveDate;

    @ApiModelProperty("明细资产名称聚合，英文逗号分隔")
    private String assetNames;

    @ApiModelProperty("领用原因")
    private String receiveReason;

    @ApiModelProperty("使用人id")
    private Long useUserId;

    @ApiModelProperty("使用人")
    private String useUserName;

    @ApiModelProperty("使用人部门名称")
    private String useDeptName;

    @ApiModelProperty("归还状态 0未归还 1部分归还 2全部归还（只读回写）")
    private Integer returnStatus;

    @ApiModelProperty("审批状态 0审批中 1审核通过 2驳回 3异常关闭 4未提交 5已取消 7拒绝")
    private Integer flowStatus;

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
