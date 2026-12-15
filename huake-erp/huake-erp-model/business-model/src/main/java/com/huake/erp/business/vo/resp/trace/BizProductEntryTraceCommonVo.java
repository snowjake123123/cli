package com.huake.erp.business.vo.resp.trace;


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
 * 生产入库单跟踪vo
 *
 * @author xiaokang
 * @since 2025-03-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizProductEntryTraceCommonVo", description = "生产入库单跟踪vo")
public class BizProductEntryTraceCommonVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -68554760349208693L;


    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("skuPdId")
    private Long skuPdId;


    /**
     * -----------------入库单信息--------------------
     */
    @ApiModelProperty("入库单-id")
    private Long entryId;

    @ApiModelProperty("入库单-单据编号")
    private String billCode;

    @ApiModelProperty("入库单-单据状态")
    private Integer billStatus;

    @ApiModelProperty("入库单-制单人名称")
    private String preparedName;

    @ApiModelProperty("入库单-单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date billDate;

    @ApiModelProperty("入库单-入库日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date entryDate;

    @ApiModelProperty("入库单-入库数量")
    private BigDecimal warehouseEntryCount;

    @ApiModelProperty("入库单-检验状态 2 未检验、3 已送检、4 已检验")
    private Integer inspectionStatus;

    public String getPdKey() {
        return this.pdId + "_" + this.skuPdId;
    }
}

