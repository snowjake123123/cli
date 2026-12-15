package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import java.math.BigDecimal;

import lombok.Data;

/**
 * 销售退货批次选择或候选：弹窗候选查询返回 WMS 实时可退批次，
 * 详情回显返回当前单已保存的批次选择行；字段按页面需要收敛。
 *
 * @author 杨海生
 * @since 2026-08-14
 */
@Data
@ApiModel("销售退货批次候选")
public class BizSaleReturnBatchItemResp {

    /**
     * WMS 可退批次稳定键；保存批次选择时以此键提交，前端按此键合并本地已选数量。
     */
    @ApiModelProperty(value = "WMS可退批次稳定键，保存批次选择时以此键提交")
    private String returnableBatchKey;

    /**
     * 来源系统批次号，WMS 按入库来源生成的系统批次号（前缀 PB/MB/OB/CB/BB/IB）。
     */
    @ApiModelProperty(value = "来源系统批次号，WMS生成的系统批次号")
    private String sourceSystemBatchNo;

    /**
     * 来源外部批次号，入库时业务方提供的外部批次标识。
     */
    @ApiModelProperty(value = "来源外部批次号，入库时业务方提供的外部批次标识")
    private String sourceExternalBatchNo;

    /**
     * WMS 已退数量，该批次累计已发生的销售退货数量。
     */
    @ApiModelProperty(value = "WMS已退数量，该批次累计已退货数量")
    private BigDecimal wmsReturnedQuantity;

    /**
     * 可退上限，等于 WMS 净实际出库数量减已退数量（不扣其他在途单占用）。
     */
    @ApiModelProperty(value = "可退上限，WMS净实际出库数量减已退数量，不扣其他在途单占用")
    private BigDecimal wmsReturnableQuantity;

    /**
     * 本单该批次已选退货数量：详情回显返回已保存数量，弹窗候选返回 0，
     * 由前端按批次稳定键合并本地已选数量。
     */
    @ApiModelProperty(value = "当前销售退货单已选择数量：详情回显返回已保存数量，弹窗候选返回0，由前端按稳定键合并本地已选")
    private BigDecimal returnQuantity;
}
