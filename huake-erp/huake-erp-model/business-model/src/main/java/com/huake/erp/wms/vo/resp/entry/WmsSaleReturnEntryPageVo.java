package com.huake.erp.wms.vo.resp.entry;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;


@Setter
@Getter
@ToString
@ApiModel(value = "WmsSaleReturnEntryPageVo", description = "WmsEntryPageVo")
public class WmsSaleReturnEntryPageVo implements Serializable {
    private static final long serialVersionUID = -45986676781473421L;
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long entryId;
    /**
     * 仓库名称
     */
    @ApiModelProperty("仓库名称")
    private String warehouseName;
    /**
     * 仓库id
     */
    @ApiModelProperty("仓库id")
    private Long warehouseId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String billCode;
    /**
     * 入库日期
     */
    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;
    /**
     * 单据日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    private Date billDate;
    /**
     * 入库类型 1标准入库2赠品 3次品
     */
    @ApiModelProperty("入库类型 1标准入库2赠品 3次品")
    private Integer entryType;

    @ApiModelProperty(value = "入库类型 1标准入库2赠品 3次品", hidden = true)
    @TableField(exist = false)
    private String entryTypeName;
    /**
     * 源单id
     */
    @ApiModelProperty("源单id")
    private Long sourceBillId;
    /**
     * 源单编号
     */
    @ApiModelProperty("源单编号")
    private String sourceBillCode;
    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型：0采购订单 1生产任务单")
    private Integer sourceBillType;
    /**
     * 源单类型
     */
    @ApiModelProperty("源单类型名称，可不传值")
    private String sourceBillTypeName;

    /**
     * 单据状态 0未完成1已完成
     */
    @ApiModelProperty("单据状态 0未完成1已完成")
    private Integer billStatus;
    /**
     * 审核状态
     */
    @ApiModelProperty("审核状态")
    private Integer flowState;
    /**
     * 到货日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("到货日期")
    private Date arrivalDate;
    /**
     * 源单制单人
     */
    @ApiModelProperty("源单制单人")
    private String sourceBillPreparedName;
    /**
     * 源单制单人
     */
    @ApiModelProperty("源单制单人")
    private String sourceBillPreparedId;
    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("制单人名称")
    @TableField(exist = false)
    private String preparedName;
    /**
     * 备注
     */
    @ApiModelProperty("备注")
    private String remarks;
    /**
     * 检验状态
     */
    @ApiModelProperty("检验状态 2 未检验、3 已送检、4 已检验")
    private Integer inspectionStatus;
    
    @ApiModelProperty("销售订单订单号")
    private Long saleOrderId;

    @ApiModelProperty("销售订单订单号")
    private String saleOrderCode;

    @ApiModelProperty("销售订单订单号")
    private Long saleOrderCreateBy;

    @ApiModelProperty("销售订单制单人")
    private String saleOrderCreateName;
    /**
     * 协作人id
     */
    @ApiModelProperty(value = "协作人id")
    private Long cooperationBy;

    /**
     * 协作人名称
     */
    @ApiModelProperty(value = "协作人名称")
    private String cooperationName;

    private Long createBy;


    private String createName;
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;
}
