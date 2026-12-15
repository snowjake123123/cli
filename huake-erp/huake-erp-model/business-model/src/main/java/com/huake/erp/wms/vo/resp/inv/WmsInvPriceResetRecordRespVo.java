package com.huake.erp.wms.vo.resp.inv;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 期初库存单价重置记录返参
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Setter
@Getter
@ToString
@ApiModel(value = "WmsInvPriceResetRecordRespVo", description = "期初库存单价重置记录返参")
public class WmsInvPriceResetRecordRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("产品id")
    private Long skuPdId;

    @ApiModelProperty("仓库id")
    private Long warehouseId;

    @ApiModelProperty("仓库名称")
    private String warehouseName;

    @ApiModelProperty("变更前单价")
    private BigDecimal beforePrice;

    @ApiModelProperty("变更后单价")
    private BigDecimal afterPrice;

    @ApiModelProperty("变更人")
    private Long createBy;

    @ApiModelProperty("变更人姓名")
    private String createName;

    @ApiModelProperty("变更时间")
    @JsonFormat(pattern = "yyyy/MM/dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
