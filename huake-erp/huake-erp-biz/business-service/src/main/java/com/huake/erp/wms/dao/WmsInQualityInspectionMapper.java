package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsInQualityInspection;
import com.huake.erp.wms.vo.resp.quality.WmsAppInQualityInspectionPageRespVo;
import com.huake.erp.wms.vo.search.WmsInQualityInspectionAppSearchVo;
import com.huake.erp.wms.vo.search.WmsInQualityInspectionSearchVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 入库检验单(WmsInQualityInspection)表数据库访问层
 *
 * @author sunxk
 * @since 2023-04-03
 */
@Mapper
public interface WmsInQualityInspectionMapper extends BaseMapper<WmsInQualityInspection> {

    /**
     * 通过ID查询单条数据
     *
     * @param inspectionId 主键
     * @return 实例对象
     */
    WmsInQualityInspection queryById(@Param("inspectionId") Long inspectionId);

    /**
     * 查询分页数据
     *
     * @param page     分页信息
     * @param searchVo 查询条件
     * @return 对象列表
     */
    @DataScope(tableAlias = "wiqi", tableColumn = "inspector_id")
    Page<WmsInQualityInspection> getInspectionList(Page<WmsInQualityInspection> page,
                                                   @Param("condition") WmsInQualityInspectionSearchVo searchVo);


    /**
     * 查询当前组织所有的入库检验单制单人
     *
     * @param orgId 当前组织
     * @return #{@link WmsInQualityInspection}
     */
    @DataScope(tableAlias = "wiqi", tableColumn = "inspector_id")
    List<WmsInQualityInspection> getInspectorList(@Param("orgId") Long orgId,
                                                  @Param("condition") WmsInQualityInspectionSearchVo searchVo);

    /**
     * 查询当前组织所有的入库检验单源制单人
     *
     * @param orgId 当前组织
     * @return #{@link WmsInQualityInspection}
     */
    @DataScope(tableAlias = "wiqi", tableColumn = "inspector_id")
    List<WmsInQualityInspection> getSourceInspectorList(@Param("orgId") Long orgId,
                                                        @Param("condition") WmsInQualityInspectionSearchVo searchVo);

    @DataScope(tableAlias = "wiqi", tableColumn = "inspector_id")
    Page<WmsAppInQualityInspectionPageRespVo> getInspectionAppList(Page<WmsInQualityInspection> page,
                                                                   @Param("condition") WmsInQualityInspectionAppSearchVo searchVo);

    @DataScope(tableAlias = "wiqi", tableColumn = "inspector_id")
    boolean isPanoramaPermission(@Param("condition") BizOrderPermissionVo permissionVo);
}
