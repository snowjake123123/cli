package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 生产退货单-选择生产订单-分页查询
 *
 * @author wangkai
 * @since 2023-06-15
 */
@Getter
@Setter
@ToString
@ApiModel("生产退货单-选择生产订单-分页查询")
public class BizProductionListGeneralResp implements Serializable {
    private static final long serialVersionUID = 7384354298964675864L;

    /**
     * 采购订单ID
     */
    @ApiModelProperty("生产订单ID")
    private Long id;
    /**
     * 订单编号
     */
    @ApiModelProperty("生产订单编号")
    private String code;
    /**
     * 单据日期
     */
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;
    /**
     * 单据状态
     */
    @ApiModelProperty("单据状态")
    private Integer billStatus;
    /**
     * 制单人ID
     */
    @ApiModelProperty("制单人ID")
    private Long preparedBy;
    /**
     * 制单人
     */
    @ApiModelProperty("制单人")
    private String preparedName;
    /**
     * 生产部门名称
     */
    @ApiModelProperty("生产部门名称")
    private String deptName;
    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;
    /**
     * 客户编码
     */
    @ApiModelProperty("客户编码")
    private String customerCode;
    /**
     * 客户名称
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 源单类型：1-内销订单, 2-出口订单
     */
    @ApiModelProperty("源单类型：1-内销订单, 2-出口订单")
    private Integer sourceOrderType;
    /**
     * 源单ID
     */
    @ApiModelProperty("源单ID")
    private Long sourceOrderId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceOrderCode;
    /**
     * 源制单人ID
     */
    @ApiModelProperty("源制单人ID")
    private String sourceCreateBy;
    /**
     * 原制单人名称
     */
    @ApiModelProperty("源制单人名称")
    private String sourceCreateByName;
    /**
     * 入库状态
     */
    @ApiModelProperty("入库状态")
    private Integer entryStatus;
}
