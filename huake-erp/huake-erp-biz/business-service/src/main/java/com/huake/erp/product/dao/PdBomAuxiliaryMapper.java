package com.huake.erp.product.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.product.entity.PdBomAuxiliary;
import com.huake.erp.product.vo.resp.PdBomAuxiliaryExternalRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * bom 辅料表 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-06-30
 */
@Mapper
public interface PdBomAuxiliaryMapper extends JhBaseMapper<PdBomAuxiliary> {

    /**
     * 获取BOM辅料信息
     *
     * @param bomId bomId
     * @return List<PdBomAuxiliaryExternalRespVo>
     */
    List<PdBomAuxiliaryExternalRespVo> listAuxiliaryExternalByBomId(@Param("bomId") Long bomId);
}
