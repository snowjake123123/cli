package com.huake.erp.fms.vo.req;

import com.huake.erp.fms.entity.FmsOtherReceiptBase;
import com.huake.erp.fms.entity.FmsOtherReceiptParticulars;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-12-25
 */
@Getter
@Setter
@ApiModel(value = "FmsOtherReceiptUpsertVo", description = "其他收款单新增修改参数")
public class FmsOtherReceiptUpsertVo implements Serializable {

    @ApiModelProperty("基础信息")
    private FmsOtherReceiptBase base;

    @ApiModelProperty("其他收款单-新增收款明细")
    private List<FmsOtherReceiptParticulars> addParticularsList;

    @ApiModelProperty("其他收款单-编辑收款明细")
    private List<FmsOtherReceiptParticulars> editParticularsList;

    @ApiModelProperty("其他收款单-删除的收款明细")
    private List<Long> deleteParticularsIds;
}
