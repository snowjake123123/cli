package com.huake.erp.business.dao;

import com.huake.erp.business.entity.BizBaseCurrencySwitchBatch;
import com.huake.erp.business.service.currency.BaseCurrencyRecalcTable;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 本位币切换重算通用数据库访问层（GGXM-2285）。
 *
 * <p>以 {@link BaseCurrencyRecalcTable} 服务端常量配置驱动动态 SQL：表名/列名仅来自
 * {@code BaseCurrencyRecalcTables} 常量清单，行值全部参数绑定。包含通用 keyset 分页
 * 读取、按列 CASE 批量回写、预检统计、抽样校验，以及成本层汇总/采购订单付款状态
 * 两个专用聚合。</p>
 *
 * @author 杨海生
 * @since 2026-10-13
 */
@Mapper
public interface BaseCurrencyRecalcMapper {

    /**
     * 批量读取原还原结转的本批金额及JSON旧值，避免跨页冲销重复换算。
     *
     * @param batch 切换批次
     * @param rowIds 被冲销的还原结转主键
     * @return 已处理原结转的金额及JSON审计旧值
     */
    @MapKey("row_id")
    List<Map<String, Object>> selectCostSettlementOriginalLogs(@Param("batch") BizBaseCurrencySwitchBatch batch,
                                                              @Param("rowIds") List<Long> rowIds);

    /**
     * 读取一页原出库对应的有效历史还原，避免全组织 JSON 一次加载。
     *
     * @param orgId 切换组织
     * @param rowIds 本页原出库结转主键
     * @return 历史还原的身份、金额、数量及成本 JSON
     */
    List<Map<String, Object>> selectCostRestorationsByOriginalIds(@Param("orgId") Long orgId,
                                                                @Param("rowIds") List<Long> rowIds);

    /**
     * 汇总租户内无法解析组织的金额行，每表返回异常数量和一个样例主键。
     * 无法归属的行不能安全分配给任何组织，因此阻断该租户的切换预检。
     *
     * @param configs 需要校验父记录归属的表配置
     * @param tenantId 批次租户 ID
     * @return 异常表、样例主键及数量，正常时为空
     */
    @MapKey("table_name")
    List<Map<String, Object>> selectUnresolvedOwners(@Param("configs") List<BaseCurrencyRecalcTable> configs,
                                                   @Param("tenantId") Long tenantId);

    /**
     * 恢复前核对历史审计引用的真实组织，防止旧租户级任务的日志再次改写其他组织。
     *
     * @param configs 需要校验父记录归属的表配置
     * @param batch 待恢复批次
     * @return 越界或无法归属的审计汇总，正常时为空
     */
    @MapKey("table_name")
    List<Map<String, Object>> selectInvalidRecoveryOwners(@Param("configs") List<BaseCurrencyRecalcTable> configs,
                                                        @Param("batch") BizBaseCurrencySwitchBatch batch);

    /**
     * keyset 分页读取一页重算行（主键升序）。
     *
     * @param cfg           表配置
     * @param batch         切换批次（含租户、组织及固定切换开始日）
     * @param lastId        上一页最后主键（首页传 null）
     * @param lastSecondId  上一页最后第二主键（复合主键表使用）
     * @param batchSize     页大小
     * @return 行数据（含表级 biz_date/date_fallback、已配置的列级日期与兜底标记及各金额列）
     */
    @MapKey("row_id")
    List<Map<String, Object>> selectRecalcPage(@Param("cfg") BaseCurrencyRecalcTable cfg,
                                               @Param("batch") BizBaseCurrencySwitchBatch batch,
                                               @Param("lastId") Long lastId,
                                               @Param("lastSecondId") Long lastSecondId,
                                               @Param("batchSize") int batchSize);

    /**
     * 预检统计行数、待换算金额的日期兜底行数（E-01）及实际估值日期范围。
     *
     * @param cfg      表配置
     * @param batch         切换批次（含租户、组织及固定切换开始日）
     * @return 单行统计（row_count/fallback_count/min_date/max_date）
     */
    @MapKey("row_count")
    List<Map<String, Object>> countRecalcRows(@Param("cfg") BaseCurrencyRecalcTable cfg,
                                              @Param("batch") BizBaseCurrencySwitchBatch batch);

    /**
     * 查询表内实际出现的业务日期集合（预检验证汇率覆盖范围，空日期以 create_time 兜底口径参与）。
     *
     * @param cfg      表配置
     * @param batch         切换批次（含租户、组织及固定切换开始日）
     * @return 去重业务日期列表
     */
    List<java.util.Date> selectDistinctBizDates(@Param("cfg") BaseCurrencyRecalcTable cfg,
                                                @Param("batch") BizBaseCurrencySwitchBatch batch);

    /**
     * 按主键集合读取指定表的本位金额行（R-05 抽样校验）。
     *
     * @param cfg      表配置
     * @param orgId    组织id
     * @param tenantId 租户id
     * @param rowIds   行主键集合
     * @return 行数据（row_id/各金额列）
     */
    @MapKey("row_id")
    List<Map<String, Object>> selectRowsByIds(@Param("cfg") BaseCurrencyRecalcTable cfg,
                                              @Param("orgId") Long orgId,
                                              @Param("tenantId") Long tenantId,
                                              @Param("rowIds") List<Long> rowIds);

    /**
     * 汇总某金额列总额（完成校验对账）。
     *
     * @param cfg          表配置
     * @param orgId        组织id
     * @param tenantId     租户id
     * @param amountColumn 金额列
     * @return 总额（空表返回 0）
     */
    BigDecimal sumAmountColumn(@Param("cfg") BaseCurrencyRecalcTable cfg,
                               @Param("orgId") Long orgId,
                               @Param("tenantId") Long tenantId,
                               @Param("amountColumn") String amountColumn);

    /**
     * 按列批量回写重算金额（单列 CASE 批量 UPDATE，一次提交整页）。
     *
     * @param cfg          表配置
     * @param amountColumn 金额列
     * @param rows         行数据（row_id/row_second_id/value）
     * @param batch        切换批次，用于无 org_id 表的组织及租户回写校验
     * @return 影响行数
     */
    int updateAmountColumn(@Param("cfg") BaseCurrencyRecalcTable cfg,
                           @Param("amountColumn") String amountColumn,
                           @Param("rows") List<Map<String, Object>> rows,
                           @Param("batch") BizBaseCurrencySwitchBatch batch);

    /**
     * 按相同组织范围批量同步各表币别标识，供切换及恢复共用。
     *
     * @param configs 配置了币别列的表范围
     * @param orgId 组织id
     * @param tenantId 租户id
     * @param literalValue 应写入的币别英文简称
     */
    void updateCurrencyColumns(@Param("configs") List<BaseCurrencyRecalcTable> configs,
                               @Param("orgId") Long orgId,
                               @Param("tenantId") Long tenantId,
                               @Param("literalValue") String literalValue);

    /**
     * 按同步范围核对币别，包含空标签及金额未变化的行。
     *
     * @param configs 配置了币别列的表范围
     * @param orgId 组织id
     * @param tenantId 租户id
     * @param literalValue 预期币别英文简称
     * @return 币别不一致的表及行数，全部一致时为空
     */
    @MapKey("table_name")
    List<Map<String, Object>> selectCurrencyColumnMismatches(@Param("configs") List<BaseCurrencyRecalcTable> configs,
                                                           @Param("orgId") Long orgId,
                                                           @Param("tenantId") Long tenantId,
                                                           @Param("literalValue") String literalValue);

    /**
     * 按成本方法汇总 FIFO 剩余层或 MWAM 有效结转余额（含归属转移双边）。
     *
     * @param orgId 组织id
     * @return 维度 + cost_method + layer_amount
     */
    @MapKey("pd_id")
    List<Map<String, Object>> sumCostBalancesByDimension(@Param("orgId") Long orgId);

    /**
     * 汇总受影响采购订单的已付申请金额（与 calculatePaymentStatus 口径一致）。
     *
     * @param orderIds 采购订单id
     * @return order_id/order_amount/paid_amount
     */
    @MapKey("order_id")
    List<Map<String, Object>> selectPurchasePaymentAgg(@Param("orderIds") List<Long> orderIds);

    /**
     * 批量回写采购订单付款状态。
     *
     * @param rows order_id/status
     * @return 影响行数
     */
    int updatePurchaseOrderPaymentStatus(@Param("rows") List<Map<String, Object>> rows);
}
