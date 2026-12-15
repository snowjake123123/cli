package com.huake.erp.business.vo.resp.trace;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.common.entity.BizLabelRelation;
import com.huake.erp.wms.vo.resp.trace.WmsEntryTraceBaseVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 销售备货跟踪的入库行，保留拆单后每张下游单据的展示字段。
 *
 * @author 杨海生
 * @since 2026-10-23
 */
@Getter
@Setter
@ApiModel(value = "BizStockingEntryTraceVo", description = "销售备货入库行")
public class BizStockingEntryTraceVo extends WmsEntryTraceBaseVo {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 入库检验状态：1 空、2 未送检、3 已送检、4 已检验。
     */
    @ApiModelProperty("入库检验状态：1 空、2 未送检、3 已送检、4 已检验")
    private Integer inspectionStatus;

    /**
     * 下游采购订单、生产任务单或委外订单 ID。
     */
    @ApiModelProperty("下游备货单据id")
    private Long orderId;

    /**
     * 下游备货单据编号。
     */
    @ApiModelProperty("下游备货单据编号")
    private String orderCode;

    /**
     * 下游单据状态，按 SKU 的 billType 对应枚举解释。
     */
    @ApiModelProperty("下游备货单据状态")
    private Integer orderStatus;

    /**
     * 下游单据日期，格式 yyyy-MM-dd，时区 GMT+8。
     */
    @ApiModelProperty("下游备货单据日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date orderDate;

    /**
     * 下游备货单据制单人姓名。
     */
    @ApiModelProperty("下游备货单据制单人姓名")
    private String createName;

    /**
     * 该采购单的 SKU 采购数量，单位为产品计量单位。
     */
    @ApiModelProperty("采购数量")
    private BigDecimal purchaseNum;

    /**
     * 该生产或委外单的 SKU 数量，单位为产品计量单位。
     */
    @ApiModelProperty("生产或委外数量")
    private BigDecimal productionNum;

    /**
     * 采购交货周期，单位为天。
     */
    @ApiModelProperty("采购交货周期(天)")
    private Integer deliveryCycle;

    /**
     * 生产或委外预计交货日期，格式 yyyy-MM-dd，时区 GMT+8。
     */
    @ApiModelProperty("预计交货日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date estimatedDeliveryDate;

    /**
     * 该下游备货单据的标签。
     */
    @ApiModelProperty("下游备货单据标签")
    private List<BizLabelRelation> labels = new ArrayList<>();
}
