package com.huake.erp.wms.vo.resp.inv;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 入库单价重置入参
 *
 * @author kimi
 * @since 2024-05-13
 **/
@Setter
@Getter
@ToString
public class WmsInvDetailRespVo {
    @ApiModelProperty(value = "产品SKUID")
    private Long skuPdId;

    @ApiModelProperty("单据id")
    private Long orderId;
    
    @ApiModelProperty("单据编号")
    private String orderCode;

    @ApiModelProperty("单据状态")
    private Integer orderStatus;
    
    @ApiModelProperty("单据类型")
    private Integer orderType;
    private String orderTypeName;
    
    @ApiModelProperty("制单人")
    private Long preparedBy;
    
    @ApiModelProperty("制单人名称")
    private String preparedName;
    
    @ApiModelProperty("单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;
    
    @ApiModelProperty("入库数量")
    private BigDecimal ibdCount;
    
    @ApiModelProperty("剩余库存数量")
    private BigDecimal invCount;
    
    @ApiModelProperty("剩余可用库存数量")
    private BigDecimal avlCount;
    
    @ApiModelProperty("当前冻结数量")
    private BigDecimal frzCount;
    
    @ApiModelProperty("已出库数量")
    private BigDecimal obdCount;
    
    @ApiModelProperty("已释放数量")
    private BigDecimal rlsCount;

}
