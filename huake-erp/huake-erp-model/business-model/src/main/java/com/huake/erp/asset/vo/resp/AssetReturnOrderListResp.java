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
 * 资产归还单列表响应
 * <p>
 * 列集合与 {@code asset:return:page:list} 字段方案一一对应，明细资产名称聚合由 Service 批量装配。
 *
 * @author heyangyang
 * @since 2026-10-25
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetReturnOrderListResp", description = "资产归还单列表响应")
public class AssetReturnOrderListResp implements Serializable {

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

    @ApiModelProperty("制单人")
    private String preparedName;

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

    @ApiModelProperty("接收人id")
    private Long receiverId;

    @ApiModelProperty("接收人")
    private String receiverName;

    @ApiModelProperty("明细资产名称聚合，英文逗号分隔")
    private String assetNames;

    @ApiModelProperty("关联领用单id")
    private Long receiveOrderId;

    @ApiModelProperty("关联领用单号")
    private String receiveOrderCode;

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
