package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmCustomerFavourite;
import com.huake.erp.crm.vo.req.CrmCustomerFavouriteSearchVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2025-03-04
 */
@Mapper
public interface CrmCustomerFavouriteMapper extends BaseMapper<CrmCustomerFavourite> {

    @DataScope(tableAlias = "ccf", tableColumn = "user_id")
    Page<CrmCustomerListVo> listCrmFavourite(Page<CrmCustomerListVo> page,
                                             @Param("record") CrmCustomerFavouriteSearchVo searchVo);

    List<Long> listCrmIdsByPageCrm(@Param("crmIds") List<Long> crmIds,
                                   @Param("userId") Long userId,
                                   @Param("orgId") Long orgId);

    @DataScope(tableAlias = "ccf", tableColumn = "user_id")
    List<CrmCustomerFavourite> listFavouriteByCrmIds(@Param("customerIds") List<Long> customerIds,
                                                     @Param("paramVo") PermissionParamVo paramVo,
                                                     @Param("orgId") Long orgId);

    @DataScope(tableAlias = "ccf", tableColumn = "user_id")
    Page<String> funnelSource(Page<String> page,
                              @Param("record") CrmCustomerFavouriteSearchVo searchVo,
                              @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "ccf", tableColumn = "user_id")
    Page<String> funnelTraceStatus(Page<String> page,
                                   @Param("record") CrmCustomerFavouriteSearchVo searchVo,
                                   @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "ccf", tableColumn = "user_id")
    List<String> funnelChargeUser(@Param("record") CrmCustomerFavouriteSearchVo searchVo,
                                  @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "ccf", tableColumn = "user_id")
    List<String> funnelFavouriteUser(@Param("record") CrmCustomerFavouriteSearchVo searchVo,
                                     @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "ccf", tableColumn = "user_id")
    Page<String> funnelBusinessType(Page<String> page,
                                    @Param("record") CrmCustomerFavouriteSearchVo searchVo,
                                    @Param("fuzzyMatch") Boolean fuzzyMatch);
}
