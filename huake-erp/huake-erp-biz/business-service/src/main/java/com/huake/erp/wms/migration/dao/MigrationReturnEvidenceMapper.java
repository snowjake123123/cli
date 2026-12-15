package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.model.MaterialReturnSplitEvidence;
import com.huake.erp.wms.migration.model.SaleReturnSplitEvidence;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 历史退货拆分证据查询。
 *
 * @author kimi0614
 * @since 2026-08-21
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface MigrationReturnEvidenceMapper {

    /**
     * 批量读取销售退货单的原出库明细拆分证据。
     *
     * @param billIds 销售退货入库单 ID
     * @return 原出库明细证据
     */
    List<SaleReturnSplitEvidence> selectSaleReturnSplitEvidence(
            @Param("billIds") List<Long> billIds);

    /**
     * 批量读取生产、委外退料对应的原实际出库 OBD 明细。
     *
     * @param billIds 退料入库单 ID
     * @return 原实际出库明细证据
     */
    List<MaterialReturnSplitEvidence> selectMaterialReturnSplitEvidence(
            @Param("billIds") List<Long> billIds);
}


