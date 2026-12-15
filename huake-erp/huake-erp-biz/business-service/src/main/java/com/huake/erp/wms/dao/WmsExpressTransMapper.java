package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wms.entity.WmsExpressTrans;
import com.huake.erp.wms.vo.search.WmsExpressTransSearchVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 快递运输表(WmsExpressTrans)表数据库访问层
 *
 * @author sunxk
 * @since 2023-05-30
 */
@Mapper
public interface WmsExpressTransMapper extends BaseMapper<WmsExpressTrans> {

    /**
     * 通过ID查询单条数据
     *
     * @param transId 主键
     * @return 实例对象
     */
    WmsExpressTrans queryById(Long transId);

    /**
     * 查询漏斗数据
     *
     * @param transSearchVo 查询条件
     * @return 对象列表
     */
    @DataScope(tableAlias = "wet", tableColumn = "create_by")
    List<WmsExpressTrans> getList(@Param("condition") WmsExpressTransSearchVo transSearchVo);

    @DataScope(tableAlias = "wet", tableColumn = "create_by")
    List<WmsExpressTrans> getFunnelData(@Param("condition") WmsExpressTransSearchVo transSearchVo);

    /**
     * 查询分页数据
     *
     * @param transSearchVo 查询条件
     * @return 对象列表
     */
    @DataScope(tableAlias = "wet", tableColumn = "create_by")
    Page<WmsExpressTrans> getList(Page<WmsExpressTrans> page,
                                  @Param("condition") WmsExpressTransSearchVo transSearchVo);

    Page<WmsExpressTrans> getListNoPermission(Page<WmsExpressTrans> page,
                                              @Param("condition") WmsExpressTransSearchVo transSearchVo);

    @DataScope(tableAlias = "wet", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("condition") BizOrderPermissionVo permissionVo);
}
