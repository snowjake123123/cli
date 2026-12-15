package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.entity.FmsForeignExchangeToBill;
import com.huake.erp.fms.vo.req.FmsForeignExchangeToBillPageReqVo;
import com.huake.erp.fms.vo.resp.FmsForeignExchangeToBillPageRespVo;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.base.vo.DownListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 外汇到账表基础信息表(FmsCollectionClaim)表数据库访问层
 *
 * @author kimi
 * @since 2023-06-01
 */
@Mapper
public interface FmsForeignExchangeToBillMapper extends BaseMapper<FmsForeignExchangeToBill> {
    /**
     * 分页获取外汇到账单
     *
     * @param page          分页数据
     * @param billPageSelVo 查询条件
     * @return 分页后的外汇到账单
     */
    @DataScope(tableAlias = "claim", tableColumn = "create_by")
    Page<FmsForeignExchangeToBillPageRespVo> page(@Param("page") Page<FmsForeignExchangeToBillPageRespVo> page,
                                                  @Param("selVo") FmsForeignExchangeToBillPageReqVo billPageSelVo);

    /**
     * 漏斗筛选-认领人
     *
     * @param orgId 组织id
     * @return 认领人集合
     */
    @DataScope(tableAlias = "fcc", tableColumn = "create_by")
    List<DownListVo> listClaimant(@Param("paramVo") PermissionParamVo paramVo, @Param("orgId") Long orgId);

    /**
     * 漏斗筛选-收款账户
     *
     * @return 收款账户集合
     */
    @DataScope(tableAlias = "fcc", tableColumn = "create_by")
    List<DownListVo> listAccount(@Param("paramVo") PermissionParamVo paramVo, @Param("orgId") Long orgId, @Param("orderType") Integer orderType);

    /**
     * 查询外汇到账单是否有全景权限
     *
     * @param permissionVo 权限查询
     * @return 是否有全景权限
     */
    @DataScope(tableAlias = "claim", tableColumn = "create_by")
    boolean isPanoramaPermission(@Param("paramVo") BizOrderPermissionVo permissionVo);

}
