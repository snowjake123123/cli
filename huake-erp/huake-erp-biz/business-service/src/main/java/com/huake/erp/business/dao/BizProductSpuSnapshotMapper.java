package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.vo.req.pd.snapshot.BizProductSkuSnapshotVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;


/**
 * 订单SPU产品快照表
 *
 * @author xiaokang
 * @since 2025-04-21
 */
@Mapper
public interface BizProductSpuSnapshotMapper extends BaseMapper<BizProductSpuSnapshot> {

    /**
     * 根据订单ID查询相关的SPU快照信息
     *
     * @param orderIds 订单ID
     * @return SPU快照信息列表
     */
    List<BizProductSpuSnapshot> querySpuSnapshotByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 根据订单ID删除相关的SPU快照信息
     *
     * @param orderIds 订单ID集合
     * @return 删除的记录数
     */
    int deleteByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 根据订单ID+产品ID集合批量删除相关的SPU快照信息
     *
     * @param orderId 订单ID
     * @param pdIds   产品ID
     * @return 删除的记录数
     */
    int deleteByOrderIdAndPdIds(@Param("orderId") Long orderId, @Param("pdIds") List<Long> pdIds);


    /**
     * 根据订单类型和订单ID查询相关的SPU快照信息
     *
     * @param orderType 订单类型
     * @param orderId   订单ID
     * @return SPU快照信息列表
     */
    List<BizProductSpuSnapshot> querySpuSnapshotByOrderTypeAndId(@Param("orderType") Integer orderType, @Param("orderId") Long orderId);

    /**
     * 根据产品ID列表从数据库中获取对应的SPU快照信息
     *
     * @param pdIds 产品ID列表
     */
    List<BizProductSpuSnapshot> getSpuByPdIds4Snapshot(@Param("pdIds") List<Long> pdIds);

    /**
     * 根据产品skuID列表从数据库中获取对应的sku快照信息
     *
     * @param skuPdIds 产品ID列表
     */
    List<BizProductSkuSnapshotVo> getSkuByPdIds4Snapshot(@Param("skuPdIds") List<Long> skuPdIds);

    /**
     * 根据快照ID列表从数据库中获取对应的SPU快照信息
     *
     * @param snapshotIds 快照    ID列表
     */
    List<BizProductSpuSnapshot> querySpuSnapshotByIds(@Param("snapshotIds") List<Long> snapshotIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizProductSpuSnapshot> listByOrderIds(@Param("saleIds") Set<Long> saleIds);

    @InterceptorIgnore(tenantLine = "true")
    List<BizProductSpuSnapshot> listSkuAndSpuByOrderIds(@Param("saleIds") Set<Long> saleIds);

    @InterceptorIgnore(tenantLine = "true")
    void deleteBySpuIds(@Param("spuSnapshotIds") List<Long> spuSnapshotIds);

}
