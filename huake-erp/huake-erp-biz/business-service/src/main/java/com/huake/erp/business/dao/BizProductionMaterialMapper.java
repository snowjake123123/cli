package com.huake.erp.business.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.business.entity.BizProductionMaterial;
import com.huake.erp.business.vo.resp.BizProductionMaterialRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 生产任务单-材料信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-07-15
 */
@Mapper
public interface BizProductionMaterialMapper extends JhBaseMapper<BizProductionMaterial> {

    List<BizProductionMaterialRespVo> getBizProductionMaterialByOrderId(@Param("orderId") Long orderId);

    List<BizProductionMaterial> selectByMaterialIdsForUpdate(@Param("materialIds") List<Long> materialIds);
}
