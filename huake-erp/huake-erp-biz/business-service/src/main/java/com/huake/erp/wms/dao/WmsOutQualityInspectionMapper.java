package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.vo.resp.quality.AppWmsOutQualityInspectionPageRespVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionCreatorVo;
import com.huake.erp.wms.vo.resp.quality.WmsOutQualityInspectionPageRespVo;
import com.huake.erp.wms.vo.search.AppWmsOutQualityInspectionSearchVo;
import com.huake.erp.wms.vo.search.WmsOutQualityInspectionSearchVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出库检验单 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-04-26
 */
@Mapper
public interface WmsOutQualityInspectionMapper extends BaseMapper<WmsOutQualityInspection> {

    /**
     * 分页查询出库检验单
     *
     * @param page   分页信息
     * @param pageVo 查询条件
     * @return 出库检验单列表数据
     */
    @DataScope(tableAlias = "inspection", tableColumn = "inspector_id")
    Page<WmsOutQualityInspectionPageRespVo> page(
            @Param("page") Page<WmsOutQualityInspectionPageRespVo> page,
            @Param("record") WmsOutQualityInspectionSearchVo pageVo);

    /**
     * 获取制单人集合
     *
     * @param vo 查询条件
     * @return 返回制单人集合
     */
    @DataScope(tableAlias = "wms_out_quality_inspection", tableColumn = "inspector_id")
    List<WmsOutQualityInspectionCreatorVo> getCreator(@Param("vo") WmsOutQualityInspectionSearchVo vo);

    /**
     * 获取源制单人信息
     *
     * @param vo 查询条件
     * @return 源制单人
     */
    @DataScope(tableAlias = "inspection", tableColumn = "inspector_id")
    List<WmsOutQualityInspectionCreatorVo> getSourceProducer(@Param("vo") WmsOutQualityInspectionSearchVo vo);

    /**
     * 手机端分页查询出库检验单
     *
     * @param page
     * @param pageVo
     * @return
     */
    @DataScope(tableAlias = "inspection", tableColumn = "inspector_id")
    Page<AppWmsOutQualityInspectionPageRespVo> appPage(@Param("page") Page<AppWmsOutQualityInspectionPageRespVo> page,
                                                       @Param("record") AppWmsOutQualityInspectionSearchVo pageVo);

    /**
     * 逻辑删除出库检验单
     *
     * @param removeInspectionIdList 删除的出库检验单ID列表
     */
    void physicalDeleteById(@Param("inspectionIdList") List<Long> removeInspectionIdList);

    /**
     * 物理删除出库检验单id信息
     *
     * @param inspectionIds 出库检验单id集合
     */
    void physicsDeleteBatchIds(@Param("inspectionIds") List<Long> inspectionIds);

    @DataScope(tableAlias = "inspection", tableColumn = "inspector_id")
    boolean isPanoramaPermission(@Param("record") BizOrderPermissionVo permissionVo);
}
