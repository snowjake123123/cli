package com.huake.erp.pm.dao;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.pm.entity.PmProductionRequisitionMaterial;
import com.huake.erp.pm.vo.req.PmProductionRequisitionMaterialReqVo;
import com.huake.erp.pm.vo.resp.PmProductionRequisitionMaterialRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 生产领料单物料信息 Mapper 接口
 *
 * @author heyangyang
 * @since 2025-07-21
 */
@Mapper
public interface PmProductionRequisitionMaterialMapper extends JhBaseMapper<PmProductionRequisitionMaterial> {

    /**
     * 根据领料单ID查询领料单物料信息
     *
     * @param requisitionId 生产领料单id
     * @return 领料单物料信息
     */
    List<PmProductionRequisitionMaterialRespVo> listMaterialByRequisitionId(Long requisitionId);

    Page<PmProductionRequisitionMaterialRespVo> page(@Param("reqVo") PmProductionRequisitionMaterialReqVo reqVo,
                                                     @Param("page") Page<PmProductionRequisitionMaterialRespVo> page);

    /**
     * 批量更新生产领料物料成本字段，避免用部分字段实体执行整行更新。
     *
     * @param updates 成本更新行
     * @return 受影响行数
     */
    int updateCostBatch(@Param("updates") List<PmProductionRequisitionMaterial> updates);
}
