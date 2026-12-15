package com.huake.erp.wms.vo.resp.trace;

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
 * 入库单跟踪vo
 *
 * @author xiaokang
 * @since 2025-01-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "WmsEntryTraceBaseVo", description = "入库单跟踪vo")
public class WmsEntryTraceBaseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3138352412286277510L;

    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    private Long entryId;
    /**
     * 单据编号
     */
    @ApiModelProperty("单据编号")
    private String billCode;
    /**
     * 单据日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("单据日期")
    private Date billDate;
    /**
     * 单据状态，5表示已作废，其他状态值参见BizOrderStatusEnum。
     */
    @ApiModelProperty("单据状态，5表示已作废，其他状态值参见BizOrderStatusEnum")
    private Integer billStatus;
    /**
     * 入库日期
     */
    @ApiModelProperty("入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;
    /**
     * 制单人id
     */
    @ApiModelProperty("制单人id")
    private Long preparedBy;

    /**
     * 制单人名称
     */
    @ApiModelProperty("制单人名称")
    private String preparedName;

    /**
     * 订单数量
     */
    @ApiModelProperty("订单数量")
    private BigDecimal orderNum;
    /**
     * 待入库
     */
    @ApiModelProperty("待入库")
    private BigDecimal unEntryCount;
    /**
     * 入库数量
     */
    @ApiModelProperty("入库数量")
    private BigDecimal warehouseEntryCount;
    /**
     * 到货数量
     */
    @ApiModelProperty("到货数量")
    private BigDecimal arrivalCount;
    /**
     * 合格数量
     */
    @ApiModelProperty("合格数量")
    private BigDecimal qualifiedNum;

}

