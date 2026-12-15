package com.huake.erp.fms.service.filing.builder;

import com.huake.erp.fms.filing.entity.FmsTaxRefundFiling;
import com.huake.erp.fms.filing.enums.FilingMaterialTypeEnum;

import java.util.List;

/**
 * 退税备案资料重建目标构建器(策略接口)。
 * 每类资料一个实现,负责按该类资料的来源关联链实时查询,计算一票资料在"此刻"的期望状态
 * (若干关联单据行 + 行下附件引用),只描述、不落库;行/文件的对齐落库统一由
 * FmsTaxRefundFilingMaterialSyncService 编排——新增资料类型 = 新增一个实现类,编排器零改动。
 *
 * <p>重建采用方案 B(惰性重建):来源模块(业务订单/发票存根/货物报关单/收款认领/WMS 结算/退税申报)
 * 附件增删、单据删除/换绑均<b>无需埋点</b>,备案库在资料/详情入口打开时调用构建器按链重算,
 * 来源已消失时清除来源引用（file_source=2），手传文件（file_source=1）移至同类未关联行。</p>
 *
 * <p>8 类资料实现状态(链路以票为起点,customs_no 为 18 位口径;默认口径详见各实现类 javadoc):</p>
 * <ul>
 *   <li>类型 1 销售合同(见 {@link FilingSalesContractTargetBuilder}):票 → 电子报关单 →
 *       sales_order_rel → 出口订单 → sys_file_related(objType=EXPORT_ORDER(13));默认口径:订单全部附件视为合同附件</li>
 *   <li>类型 2 采购合同(见 {@link FilingPurchaseContractTargetBuilder}):票 → … sales_order_rel →
 *       出口订单 →(sale_order_id)采购订单 → sys_file_related(objType=PURCHASE_ORDER(15));默认口径同类型 1</li>
 *   <li>类型 3 进项发票(见 {@link FilingVatInvoiceTargetBuilder}):票 → 电子报关单 →
 *       related_document(INPUT_INVOICE_STUB 现成实时视图)→ 存根原件(objType=INVOICE_STUB(201));
 *       默认口径:视图行按存根ID去重,一存根一行</li>
 *   <li>类型 4 报关单证(见 {@link FilingCustomsOriginalTargetBuilder}):票 → 货物报关单原件表
 *       (sys_file_related,objType=GOODS_CUSTOMS_ORIGINAL(204),直接挂票)</li>
 *   <li>类型 5 收汇凭证(见 {@link FilingReceiptVoucherTargetBuilder}):票 → … sales_order_rel →
 *       出口订单 → 认领单 relate(type=13)→ 认领单(type=34)水单;默认口径:一认领单一行,有水单即文件</li>
 *   <li>类型 6 提运单没有来源构建器，上传使用未关联行。</li>
 *   <li>类型 7 运单(见 {@link FilingWaybillTargetBuilder}):票 → … sales_order_rel → 出口订单 →
 *       销售出库单(orderType=13)→ 结算单(sourceBillType=9)→ 附件(objType=WMS_SETTLEMENT_ORDER(58));
 *       默认口径:一结算单一行,附件全部视为运单附件</li>
 *   <li>类型 8 退税申报表(见 {@link FilingTaxRefundDeclTargetBuilder}):票 → 申报明细(sys_customs_no)
 *       → 批次 source_file_id,直接挂票</li>
 * </ul>
 *
 * <p>各类型的来源撬动点(附件增删/单据删除/换绑)详见各实现类 javadoc——方案 B 下
 * 这些撬动点无需任何埋点,重建自动感知。</p>
 *
 * @author jiangzhongcheng
 * @since 2026-11-07
 */
public interface FilingMaterialTargetBuilder {

    /**
     * 本构建器负责的资料类型(用于日志/排障定位,不参与编排选择——编排器聚合全部实现)。
     */
    FilingMaterialTypeEnum materialType();

    /**
     * 构建该票该类资料的重建目标(可多行:如一票多申报批次各一行)。
     *
     * @param filing 备案库主表行(含 orgId/customsNo)
     * @return 目标行列表;该票该类来源整链不存在时返回空列表(编排器据此清理既有同步行)
     */
    List<FilingMaterialTarget> buildTargets(FmsTaxRefundFiling filing);
}
