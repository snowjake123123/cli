package com.huake.erp.crm.dao;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户交接记录表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-03-20
 */
@Mapper
public interface CrmMonitorMapper extends BaseMapper<CrmCustomerBase> {

    /**
     * 监管客户列表分页查询
     *
     * @param page    分页
     * @param pageSel 查询条件
     * @return 分页查询结果
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<CrmCustomerListVo> page(@Param("page") Page<CrmCustomerListVo> page,
                                 @Param("record") CrmCustomerBaseDynamicDataPageSelVo pageSel);

    /**
     * 分页查询私海团队客户与当前用户可见的公海客户。
     *
     * @param page    分页参数
     * @param pageSel 查询条件
     * @return 合并后的客户分页数据
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<CrmCustomerListVo> privateAndOpenPage(@Param("page") Page<CrmCustomerListVo> page,
                                               @Param("record") CrmCustomerBaseDynamicDataPageSelVo pageSel);

    @DataScope(tableAlias = "cu", tableColumn = "user_id")
    List<Long> getPrivateUserIds(@Param("record") CrmCustomerBaseDynamicDataPageSelVo reqVo);

    List<Long> openSeaDepts(@Param("record") CrmCustomerBaseDynamicDataPageSelVo reqVo);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<Long> selectMonitorCustomerId(@Param("record") CrmCustomerBaseDynamicDataPageSelVo pageSelVo);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<Long> selectMonitorChangeCustomerId(@Param("record") CrmCustomerBaseDynamicDataPageSelVo pageSelVo);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Long selectMonitorCount(@Param("record") CrmCustomerBaseDynamicDataPageSelVo pageSelVo);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<String> funnelSource(@Param("page") Page<String> page,
                              @Param("record") CrmCustomerBaseDynamicDataPageSelVo pageSel,
                              @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<String> funnelTraceStatus(@Param("page") Page<String> page,
                                   @Param("record") CrmCustomerBaseDynamicDataPageSelVo pageSel,
                                   @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<String> funnelBusinessType(@Param("page") Page<String> page,
                                    @Param("record") CrmCustomerBaseDynamicDataPageSelVo pageSel,
                                    @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> selectPrivateAndOpenUserId(@Param("record") CrmCustomerBaseDynamicDataPageSelVo queryVo, @Param("fuzzyMatch") Boolean fuzzyMatch);

    Integer countOtherCustomerCount(@Param("record") CrmCustomerBaseDynamicDataPageSelVo queryVo);

    List<String> selectOpenDeptId(@Param("record") CrmCustomerBaseDynamicDataPageSelVo queryVo);

    Page<String> funnelCustomerTagName(@Param("stringPage") Page<String> stringPage,
                                       @Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBaseDynamicDataPageSelVo,
                                       @Param("fuzzyMatch") Boolean fuzzyMatch);
}
