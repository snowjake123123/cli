package com.huake.erp.fms.customs.vo.req;

import com.huake.erp.fms.customs.vo.resp.CustomsSalesOrderGroupRespVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;

/**
 * 配单明细保存参数。
 *
 * <p>入参结构与电子报关单详情接口返参中的 allocationGroups 完全一致：前端只需把详情返参的
 * allocationGroups 按销售订单、采购订单、配单行的嵌套结构回传，并覆盖人工确认后的配单数量、
 * 配单金额和退税率即可。详情返参的 declaration（报关单主表快照）和 items（报关商品明细）
 * 不参与保存，报关单 ID 通过路径参数传入。</p>
 *
 * <p>配单行通过 customsItemId 归属到报关商品明细，未出现在入参中的商品行按已清空配单处理，
 * 因此不需要再单独传递商品明细 ID 和商品明细版本号。</p>
 *
 * @author sunxk
 * @since 2026-09-15
 */
@Getter
@Setter
@ApiModel(value = "CustomsAllocationSaveReqVo", description = "配单明细保存参数")
public class CustomsAllocationSaveReqVo {

    @ApiModelProperty("报关单主表 ID")
    @NotNull(message = "{NotNull.CustomsAllocationSaveReqVo.customsId}")
    private Long customsId;

    @ApiModelProperty("按销售订单、采购订单嵌套分组的配单明细，结构同详情接口返参的 allocationGroups")
    private List<CustomsSalesOrderGroupRespVo> allocationGroups;

    /**
     * 人工确认的总预计退税金额，固定 CNY，不随组织本位币切换。
     */
    @ApiModelProperty("总预计退税金额（固定CNY，不随组织本位币切换）")
    private BigDecimal estimatedRefundAmount;

}
