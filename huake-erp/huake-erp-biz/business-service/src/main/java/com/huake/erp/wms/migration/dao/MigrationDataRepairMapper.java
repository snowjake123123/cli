package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.wms.migration.model.MigrationEcommerceAnchorRow;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 迁移错位数据修复专用数据访问（TX-174/TX-175）：电商行锚修正的 ERP 侧映射枚举。
 *
 * <p>类级豁免租户行级拦截器（与迁移成本通道同款），跨租户全量枚举；
 * 订单/SKU 快照表无 delete_flag 的以父表为准。</p>
 *
 * @author kimi0614
 * @since 2026-10-14
 */
@InterceptorIgnore(tenantLine = "true")
@Mapper
public interface MigrationDataRepairMapper {

    /**
     * 枚举全部租户电商订单（135/136）SKU 行到产品行/出库单 SKU 行的映射。
     *
     * @return 映射行（同一订单 SKU 行可能因多出库单拆出多行，由服务层去重裁定）
     */
    List<MigrationEcommerceAnchorRow> selectEcommerceAnchorRows();
}
