package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 订单SKU产品快照表
 *
 * @author xiaokang
 * @since 2025-04-21
 */
@Mapper
public interface BizProductSkuSnapshotMapper extends JhBaseMapper<BizProductSkuSnapshot> {

    /**
     * 根据SPU快照ID查询相关的SKU快照信息
     *
     * @param spuSnapshotId SPU快照ID
     * @return SKU快照信息列表
     */
    List<BizProductSkuSnapshot> querySkuSnapshotBySpuSnapshotId(@Param("spuSnapshotId") Long spuSnapshotId);

    /**
     * 根据SKU快照ID查询快照，并补充关联SPU快照中的产品ID。
     *
     * @param skuSnapshotIds SKU快照ID列表
     * @return SKU快照信息列表
     */
    List<BizProductSkuSnapshot> querySkuSnapshotWithProductByIds(@Param("skuSnapshotIds") List<Long> skuSnapshotIds);

    /**
     * 跨租户按SKU快照ID批量查询快照并联查SPU快照补产品ID（TX-100 后续：销售退货批次明细重建专用；
     * 快照表本身无 pd_id 列，产品 ID 必须来自 SPU 快照联查）。
     *
     * @param skuSnapshotIds SKU快照ID列表
     * @return SKU快照信息列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<BizProductSkuSnapshot> querySkuSnapshotWithProductByIdsIgnoreTenant(
            @Param("skuSnapshotIds") List<Long> skuSnapshotIds);

    int deleteByOrderIds(@Param("orderIds") List<Long> orderIds);

    int batchInsert(@Param("list") List<BizProductSkuSnapshot> list);

    @InterceptorIgnore(tenantLine = "true")
    void deleteBySkuIds(@Param("skuSnapshotIds") List<Long> skuSnapshotIds);

}
