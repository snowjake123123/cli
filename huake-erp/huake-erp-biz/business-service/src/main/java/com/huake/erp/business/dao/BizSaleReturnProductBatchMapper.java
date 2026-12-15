package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizSaleReturnProductBatch;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 销售退货批次选择持久化。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Mapper
public interface BizSaleReturnProductBatchMapper extends BaseMapper<BizSaleReturnProductBatch> {

    /**
     * 跨租户批量插入批次明细重建行（TX-100 后续专用，tenant_id 以行数据为准）。
     *
     * @param rows 重建行
     * @return 写入行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertRebuildRows(@Param("rows") List<BizSaleReturnProductBatch> rows);

    /**
     * 物理清空销售退货批次选择行全部数据（TX-100 后续：迁移废弃专用）。
     *
     * <p>批次选择行是迁移重建接口基于迁移生成的 WMS 批次身份写入的衍生物，迁移废弃后
     * 行内稳定键中的系统批次 ID 必然失效；仅限上线前迁移演练场景执行，此时表内数据
     * 全部来自重建接口，清空后供重跑全链路后重新重建。</p>
     *
     * @return 删除行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int physicalDeleteAllRebuildRows();

    /**
     * 按销售主体和批次稳定键聚合已完成销售退货单的批次已退数量。
     *
     * <p>已退口径为该销售订单下全部已完成（bill_status=3）销售退货单的批次退货数量合计，
     * 不依赖退货是否已生成入库实收；未完成与执行中单据不占用可退数量。</p>
     *
     * @param saleType            源头销售订单类型
     * @param saleId              源头销售订单 ID
     * @param orgId               组织 ID
     * @param returnableBatchKeys WMS 可退批次稳定键集合
     * @return 批次稳定键到已退数量合计的映射行（returnableBatchKey + returnQuantity）
     */
    List<BizSaleReturnProductBatch> listCompletedReturnedByKeys(@Param("saleType") Integer saleType,
                                                                @Param("saleId") Long saleId,
                                                                @Param("orgId") Long orgId,
                                                                @Param("returnableBatchKeys") List<String> returnableBatchKeys);
}
