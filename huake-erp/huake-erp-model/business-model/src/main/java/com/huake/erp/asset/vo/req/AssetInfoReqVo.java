package com.huake.erp.asset.vo.req;

import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 资产档案新增/修改入参，按落库表分四层：基础信息（asset_info + 分类）、采购信息、财务信息、使用管理信息。
 * 净值与溯源列（purchase_order_id/entry_id/entry_detail_id/stock_qty）不接收。
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoReqVo", description = "资产档案新增/修改入参")
public class AssetInfoReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "基础信息", required = true)
    @NotNull
    @Valid
    private AssetInfoBaseVo base = new AssetInfoBaseVo();

    @ApiModelProperty("采购信息")
    @Valid
    private AssetInfoPurchaseVo purchaseInfo = new AssetInfoPurchaseVo();

    @ApiModelProperty("财务信息")
    @Valid
    private AssetInfoFinanceVo financeInfo = new AssetInfoFinanceVo();

    @ApiModelProperty(value = "使用管理信息", required = true)
    @NotNull
    @Valid
    private AssetInfoMgrVo mgrInfo = new AssetInfoMgrVo();

    @ApiModelProperty("附件：资产图片 objType=204、资产档案采购合同 objType=207，各一个元素")
    @Valid
    private List<BizFileReq> fileReq;
}
