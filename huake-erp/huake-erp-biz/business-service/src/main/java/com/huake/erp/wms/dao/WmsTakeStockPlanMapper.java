package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsInventoryCheckPlanBase;
import com.huake.erp.wms.vo.req.WmsInventoryCheckPlanReqVo;
import com.huake.erp.wms.vo.resp.inv.WmsInventoryCheckPlanPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Mapper
public interface WmsTakeStockPlanMapper extends BaseMapper<WmsInventoryCheckPlanBase> {

    /**
     * 分页查询库存盘点计划单列表
     *
     * @param page  分页模型
     * @param reqVo 查询参数
     * @return 库存盘点计划单列表
     */
    @DataScope(tableAlias = "wicp", tableColumn = "create_by")
    Page<WmsInventoryCheckPlanPageVo> findList(Page<WmsInventoryCheckPlanPageVo> page,
                                               @Param("reqVo") WmsInventoryCheckPlanReqVo reqVo);

    /**
     * 是否有权限查询
     *
     * @param permissionVo 权限参数
     * @return 是否有权限
     */
    @DataScope(tableAlias = "wicp", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("reqVo") BizOrderPermissionVo permissionVo);
}
