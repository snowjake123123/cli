package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 手机端-库存余额出入库记录行。
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@Getter
@Setter
@ApiModel("手机端-库存余额出入库记录行")
public class WmsMobileInvRecordRespVo {

    /**
     * 仓位编码
     */
    @ApiModelProperty(value = "仓位编码")
    private String positionCode;

    /**
     * 操作时间
     */
    @ApiModelProperty(value = "操作时间")
    private Date operateTime;

    /**
     * 单据编号
     */
    @ApiModelProperty(value = "单据编号")
    private String orderCode;

    /**
     * 单据类型
     */
    @ApiModelProperty(value = "单据类型")
    private Integer orderType;

    /**
     * 操作类型：1 入库，2 出库
     */
    @ApiModelProperty(value = "操作类型：1 入库，2 出库")
    private Integer operateType;

    /**
     * 操作数量
     */
    @ApiModelProperty(value = "操作数量")
    private BigDecimal operateCount;

    /**
     * 制单人姓名
     */
    @ApiModelProperty(value = "制单人姓名")
    private String orderCreateName;

    /**
     * 系统批次号
     */
    @ApiModelProperty(value = "系统批次号")
    private String systemBatchNo;

    /**
     * 外部批次号
     */
    @ApiModelProperty(value = "外部批次号")
    private String externalBatchNo;

    /**
     * 系统批次类型（批次来源）：1 采购，2 生产，3 委外，4 其他，5 期初，6 退货
     */
    @ApiModelProperty(value = "系统批次类型（批次来源）：1 采购，2 生产，3 委外，4 其他，5 期初，6 退货")
    private Integer systemBatchType;
}
