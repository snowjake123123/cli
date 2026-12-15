package com.huake.erp.pm.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrderMaterial;
import com.huake.erp.pm.vo.resp.PmOutsourcingOrderMaterialDetailRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 委外订单-材料信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Mapper
public interface PmOutsourcingOrderMaterialMapper extends JhBaseMapper<PmOutsourcingOrderMaterial> {

    /**
     * 获取委外订单-材料信息表
     *
     * @param orderId 委外订单ID
     * @return 委外订单-材料信息表
     */
    List<PmOutsourcingOrderMaterialDetailRespVo> getPmOutsourcingOrderMaterialByOrderId(@Param("orderId") Long orderId);

    List<PmOutsourcingOrderMaterial> selectByMaterialIdsForUpdate(@Param("materialIds") List<Long> materialIds);
}
