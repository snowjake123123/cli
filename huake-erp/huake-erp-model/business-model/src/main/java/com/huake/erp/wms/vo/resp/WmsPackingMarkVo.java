package com.huake.erp.wms.vo.resp;

import com.huake.erp.business.vo.resp.BizExportMarkVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 拣配包装单相关唛头反参
 *
 * @author jiangzc
 * @since 2023-07-26
 */
@Setter
@Getter
@ToString
@ApiModel("拣配包装单相关唛头反参")
public class WmsPackingMarkVo extends BizExportMarkVo {

    /**
     * 销售订单id
     */
    @ApiModelProperty(value = "销售订单id")
    private Long saleOrderId;

    /**
     * 销售订单编码
     */
    @ApiModelProperty(value = "销售订单编码")
    private String saleOrderCode;

    /**
     * 销售订单类型
     */
    @ApiModelProperty(value = "销售订单类型")
    private Integer saleOrderType;

    @ApiModelProperty(value = "订单条款id")
    private Long clauseId;

    @ApiModelProperty(value = "订单条款名称")
    private String clauseName;

    @ApiModelProperty(value = "贸易术语：0:EXW 1:FCA 2:CPT 3:CIP 4:DAT 5:DAP 6:DDP 7:FAS 8:FOB 9:CRF 10:DIF")
    private Integer tradeTerm;
}
