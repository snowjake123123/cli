package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 销售记录列表响应扩展实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-02-19
 */
@Setter
@Getter
@ToString
@ApiModel("销售记录列表响应")
public class BizSalePageExtVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -995556917792259484L;

    private List<BizSalePageVo> records;
    private long total;
    private long size;
    private long current;

    @ApiModelProperty("本位币总额")
    private BigDecimal totalBaseCurrencyAmount;


}
