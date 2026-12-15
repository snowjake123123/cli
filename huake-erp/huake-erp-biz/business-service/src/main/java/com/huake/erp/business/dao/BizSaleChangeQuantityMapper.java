package com.huake.erp.business.dao;

import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.internal.model.SaleChangeQuantityTarget;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 按原产品行批量更新销售变更涉及的字段，保留当前入库、出库、收款和开票数量及金额。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Mapper
public interface BizSaleChangeQuantityMapper {

    /**
     * 只更新供货计划的币别，避免同时清空备注、跟单人等允许写入空值的字段。
     *
     * @param rows 计划币别目标
     * @param orgId 当前组织
     * @return 匹配行数
     */
    int updatePlanCurrencies(@Param("rows") List<BizSupplyPlanBase> rows, @Param("orgId") Long orgId);

    /**
     * 只更新出运计划单的币别和金额，保留港口、船期、跟单人等其他信息。
     *
     * @param rows 出运金额目标
     * @param orgId 当前组织
     * @return 匹配行数
     */
    int updateInvoiceAmounts(@Param("rows") List<WmsInvoiceBase> rows, @Param("orgId") Long orgId);

    /**
     * 按采购订单产品行更新供本销售订单使用的数量，不改采购合同数量。
     *
     * @param rows 采购产品行ID及变更后供本销售使用的数量
     * @param orgId 当前组织ID
     * @return 实际匹配行数
     */
    int updatePurchaseShares(@Param("rows") List<SaleChangeQuantityTarget> rows, @Param("orgId") Long orgId);

    /**
     * 按生产订单产品行更新供本销售订单使用的数量，不改生产合同数量。
     *
     * @param rows 生产产品行ID及变更后供本销售使用的数量
     * @param orgId 当前组织ID
     * @return 实际匹配行数
     */
    int updateProductionShares(@Param("rows") List<SaleChangeQuantityTarget> rows, @Param("orgId") Long orgId);

    /**
     * 按委外订单产品行更新供本销售订单使用的数量，不改委外合同数量。
     *
     * @param rows 委外产品行ID及变更后供本销售使用的数量
     * @param orgId 当前组织ID
     * @return 实际匹配行数
     */
    int updateOutsourcingShares(@Param("rows") List<SaleChangeQuantityTarget> rows, @Param("orgId") Long orgId);

    /**
     * 更新未完成采购入库单中为本销售订单保留的待入库数量。
     *
     * @param rows 采购入库产品行ID及变更后为本销售保留的待入库数量
     * @param orgId 当前组织ID
     * @return 实际匹配行数
     */
    int updatePurchaseEntryBudgets(@Param("rows") List<SaleChangeQuantityTarget> rows, @Param("orgId") Long orgId);

    /**
     * 更新未完成生产入库单中为本销售订单保留的待入库数量。
     *
     * @param rows 生产入库产品行ID及变更后为本销售保留的待入库数量
     * @param orgId 当前组织ID
     * @return 实际匹配行数
     */
    int updateProductionEntryBudgets(@Param("rows") List<SaleChangeQuantityTarget> rows, @Param("orgId") Long orgId);

    /**
     * 更新未完成委外入库单中为本销售订单保留的待入库数量。
     *
     * @param rows 委外入库产品行ID及变更后为本销售保留的待入库数量
     * @param orgId 当前组织ID
     * @return 实际匹配行数
     */
    int updateOutsourcingEntryBudgets(@Param("rows") List<SaleChangeQuantityTarget> rows, @Param("orgId") Long orgId);

    /**
     * 更新供货计划SKU本批标品、赠品数量，以及仍为本销售保留的已入库数量。
     *
     * @param rows 供货计划SKU行ID、本批标品赠品数量及保留的已入库数量
     * @param orgId 当前组织ID
     * @return 实际匹配行数
     */
    int updatePlanSkus(@Param("rows") List<BizSupplyPlanProductSku> rows, @Param("orgId") Long orgId);

    /**
     * 更新供货计划产品的销售订单数量，以及此前各张供货计划已安排的累计数量。
     *
     * @param rows 供货计划产品行ID、销售订单数量及此前累计安排数量
     * @param orgId 当前组织ID
     * @return 实际匹配行数
     */
    int updatePlanProducts(@Param("rows") List<BizSupplyPlanProduct> rows, @Param("orgId") Long orgId);

    /**
     * 在原内销产品行更新合同信息，保留当前入库、出库和财务数据及产品快照ID。
     *
     * @param versionId 已批准完整版本
     * @param saleId 原销售订单ID
     * @return 实际匹配到的原销售产品行数
     */
    int applyDomesticProductContracts(@Param("versionId") Long versionId, @Param("saleId") Long saleId);

    /**
     * 只更新内销订单基本合同信息，保留当前收款、开票、出库及审批状态。
     *
     * @param versionId 已批准完整版本
     * @param saleId 原销售订单ID
     * @param orgId 当前组织ID
     * @return 匹配的原销售头数
     */
    int applyDomesticBaseContract(@Param("versionId") Long versionId, @Param("saleId") Long saleId, @Param("orgId") Long orgId);

    /**
     * 在原出口产品行更新合同信息，保留当前入库、出库和财务数据及产品快照ID。
     *
     * @param versionId 已批准完整版本
     * @param saleId 原销售订单ID
     * @return 实际匹配到的原销售产品行数
     */
    int applyExportProductContracts(@Param("versionId") Long versionId, @Param("saleId") Long saleId);

    /**
     * 只更新出口订单基本合同信息，保留当前收款、开票、出库及审批状态。
     *
     * @param versionId 已批准完整版本
     * @param saleId 原销售订单ID
     * @param orgId 当前组织ID
     * @return 匹配的原销售头数
     */
    int applyExportBaseContract(@Param("versionId") Long versionId, @Param("saleId") Long saleId, @Param("orgId") Long orgId);
    /**
     * 查询当前组织下指定供货计划对应的销售订单ID。
     *
     * @param ids 供货计划ID集合
     * @param orgId 当前组织ID
     * @return 去重后的销售订单ID集合
     */
    List<Long> selectPlanSales(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);

    /**
     * 查询当前组织下指定采购订单对应的销售订单ID。
     *
     * @param ids 采购订单ID集合
     * @param orgId 当前组织ID
     * @return 去重后的销售订单ID集合
     */
    List<Long> selectPurchaseSales(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);

    /**
     * 根据出运产品明细查询对应的全部销售订单ID。
     *
     * @param ids 出运计划单ID集合
     * @param orgId 当前组织ID
     * @return 去重后的销售订单ID集合
     */
    List<Long> selectInvoiceSales(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);

    /**
     * 根据拣配单关联的出运计划单查询对应的全部销售订单ID。
     *
     * @param ids 拣配单ID集合
     * @param orgId 当前组织ID
     * @return 去重后的销售订单ID集合
     */
    List<Long> selectPackingSales(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);

    /**
     * 根据采购、生产或委外入库单的来源订单查询销售订单ID；其他入库类型不参与本查询。
     *
     * @param ids 入库单ID集合
     * @param kind 来源类型：1采购、2生产、5委外
     * @param orgId 当前组织ID
     * @return 去重后的销售订单ID集合
     */
    List<Long> selectEntrySales(@Param("ids") List<Long> ids, @Param("kind") Integer kind, @Param("orgId") Long orgId);

    /**
     * 按审批时保存的数量更新未完成出运计划单的SKU行，只修改指定数量字段。
     *
     * @param rows 出运SKU行ID及审批时保存的最终数量
     * @param orgId 当前组织
     * @return 匹配行数
     */
    int updateInvoiceQuantity(@Param("rows") List<WmsInvoiceProductSku> rows, @Param("orgId") Long orgId);

    /**
     * 按审批时保存的数量更新未完成拣配单的SKU行，只修改指定数量字段。
     *
     * @param rows 拣配SKU行ID及审批时保存的最终数量
     * @param orgId 当前组织
     * @return 匹配行数
     */
    int updatePackingQuantity(@Param("rows") List<WmsPackingProductSkuInfo> rows, @Param("orgId") Long orgId);

    /**
     * 按审批时保存的数量更新未完成拣配单的产品行，只修改指定数量字段。
     *
     * @param rows 拣配产品行ID及审批时保存的最终数量
     * @param orgId 当前组织
     * @return 匹配行数
     */
    int updatePackingProductQuantity(@Param("rows") List<WmsPackingProduct> rows, @Param("orgId") Long orgId);

    /**
     * 按审批时保存的数量更新未完成普通出库单的SKU行，只修改指定数量字段。
     *
     * @param rows 出库SKU行ID及审批时保存的最终数量
     * @param orgId 当前组织
     * @return 匹配行数
     */
    int updateOutboundQuantity(@Param("rows") List<WmsOutboundDeliveryProductSku> rows, @Param("orgId") Long orgId);

    /**
     * 按审批时保存的数量更新未完成普通出库单的产品行，只修改指定数量字段。
     *
     * @param rows 出库产品行ID及审批时保存的最终数量
     * @param orgId 当前组织
     * @return 匹配行数
     */
    int updateOutboundProductQuantity(@Param("rows") List<WmsOutboundDeliveryProduct> rows, @Param("orgId") Long orgId);
    /**
     * 取消审批后，将未完成单据重置为待编辑状态，不修改已完成单据。
     *
     * @param type 审批方案中保存的单据类型
     * @param ids 本次需要取消审批的原单据ID集合
     * @param orgId 当前组织
     * @return 匹配行数
     */
    int resetPreparedBills(@Param("type") Integer type, @Param("ids") List<Long> ids, @Param("orgId") Long orgId);
    /**
     * 清除采购欠入库草稿从已完成批次继承的工厂直发信息，不修改已完成的入库批次。
     *
     * @param ids 任务中保存的历史采购欠入库草稿ID集合
     * @param orgId 当前组织
     * @return 影响行数
     */
    int clearLegacyEntryPositions(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);

    /**
     * 清除生产欠入库草稿从已完成批次继承的工厂直发信息，不修改已完成的入库批次。
     *
     * @param ids 任务中保存的历史生产欠入库草稿ID集合
     * @param orgId 当前组织
     * @return 影响行数
     */
    int clearLegacyEntryProducts(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);

    /**
     * 清除委外欠入库草稿从已完成批次继承的工厂直发信息，不修改已完成的入库批次。
     *
     * @param ids 任务中保存的历史委外欠入库草稿ID集合
     * @param orgId 当前组织
     * @return 影响行数
     */
    int clearLegacyEntryHeads(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);
}
