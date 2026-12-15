package com.huake.erp.report.vo.resp.purchase;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 供货商销售售后SKU产品行明细。
 *
 * @author kimi0614
 * @since 2026-11-03
 */
@Getter
@Setter
@ApiModel("供货商销售售后SKU产品行明细")
public class SupplierAfterSalesDetailRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 售后SKU产品行ID，分页记录标识。
     */
    @ApiModelProperty("售后SKU产品行ID，分页记录标识")
    private Long id;

    /**
     * 销售售后服务单ID。
     */
    @ApiModelProperty("销售售后服务单ID")
    private Long billId;

    /**
     * 销售售后服务单编号。
     */
    @ApiModelProperty("销售售后服务单编号")
    private String billCode;

    /**
     * 售后日期，东八区 yyyy-MM-dd。
     */
    @ApiModelProperty("售后日期，东八区 yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    /**
     * 关联销售订单类型，12内销、13出口。
     */
    @ApiModelProperty("关联销售订单类型，12内销、13出口")
    private Integer sourceBillType;

    /**
     * 关联销售订单ID。
     */
    @ApiModelProperty("关联销售订单ID")
    private Long sourceBillId;

    /**
     * 经类型及ID核验的销售订单编号。
     */
    @ApiModelProperty("经类型及ID核验的销售订单编号")
    private String salesOrderNo;

    /**
     * 当前售后SKU行所属的售后SPU产品行ID。
     */
    @ApiModelProperty("当前售后SKU行所属的售后SPU产品行ID")
    private Long billProductSpuId;

    /**
     * 关联SPU快照保存的产品档案ID。
     */
    @ApiModelProperty("关联SPU快照保存的产品档案ID")
    private Long pdId;

    /**
     * 关联SPU快照保存的产品编码。
     */
    @ApiModelProperty("关联SPU快照保存的产品编码")
    private String pdCode;

    /**
     * 当前售后SKU快照保存的SKU产品ID。
     */
    @ApiModelProperty("当前售后SKU快照保存的SKU产品ID")
    private Long skuPdId;

    /**
     * 当前售后SKU快照保存的SKU产品编码。
     */
    @ApiModelProperty("当前售后SKU快照保存的SKU产品编码")
    private String skuPdCode;

    /**
     * 关联SPU快照产品名称。
     */
    @ApiModelProperty("关联SPU快照产品名称")
    private String pdName;

    /**
     * 关联SPU快照规格，不使用型号替代。
     */
    @ApiModelProperty("关联SPU快照规格，不使用型号替代")
    private String specsCnName;

    /**
     * 当前售后SKU产品行的问题描述。
     */
    @ApiModelProperty("当前售后SKU产品行的问题描述")
    private String afterSalesReason;

    /**
     * 售后服务单原有单据状态值，1未完成、3已完成。
     */
    @ApiModelProperty("售后服务单原有单据状态值，1未完成、3已完成")
    private Integer billStatus;
}
