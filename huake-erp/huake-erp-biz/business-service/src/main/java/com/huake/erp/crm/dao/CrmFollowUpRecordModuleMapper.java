package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmFollowUpRecordModulePageSelVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordModuleMethodRespVo;
import com.huake.erp.crm.vo.resp.CrmFollowUpRecordModuleRespVo;
import com.huake.erp.user.annotation.AccessControl;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 跟进记录 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-04-12
 */
@Mapper
public interface CrmFollowUpRecordModuleMapper extends BaseMapper<CrmCustomerBase> {

    /**
     * 分页查询跟进记录(整模块)
     *
     * @param page      分页数据
     * @param pageSelVo 查询条件
     * @return 客户跟进记录
     */
    @AccessControl
    Page<CrmFollowUpRecordModuleRespVo> page(@Param("page") Page<CrmFollowUpRecordModuleRespVo> page,
                                             @Param("record") CrmFollowUpRecordModulePageSelVo pageSelVo);

    /**
     * 跟进方式获取
     *
     * @param pageSelVo 查询条件
     * @return 跟进方式返回
     */
    @AccessControl
    List<CrmFollowUpRecordModuleMethodRespVo> count(@Param("record") CrmFollowUpRecordModulePageSelVo pageSelVo);

    /**
     * 漏斗跟进来源获取
     *
     * @param pageSelVo 查询条件
     * @return 跟进来源
     */
    @AccessControl
    Page<String> funnelFollowUpModeName(@Param("page") Page<String> page,
                                        @Param("record") CrmFollowUpRecordModulePageSelVo pageSelVo,
                                        @Param("fuzzyMatch") Boolean fuzzyMatch);

    /**
     * 记录人
     *
     * @param pageSelVo 查询条件
     * @return 记录人
     */
    @AccessControl
    List<String> funnelFollowUpName(@Param("record") CrmFollowUpRecordModulePageSelVo pageSelVo,
                                    @Param("fuzzyMatch") Boolean fuzzyMatch);

    /**
     * 分管人获取
     *
     * @param pageSelVo
     * @return
     */
    @AccessControl
    List<String> funnelChargeUser(@Param("record") CrmFollowUpRecordModulePageSelVo pageSelVo,
                                  @Param("fuzzyMatch") Boolean fuzzyMatch);

    /**
     * 客户来源
     *
     * @param pageSelVo 查询条件
     * @return 客户来源
     */
    @AccessControl
    Page<String> funnelSource(@Param("page") Page<String> page,
                              @Param("record") CrmFollowUpRecordModulePageSelVo pageSelVo,
                              @Param("fuzzyMatch") Boolean fuzzyMatch);

    /**
     * 跟进状态
     *
     * @param pageSelVo 查询条件
     * @return 跟进状态
     */
    @AccessControl
    Page<String> funnelTraceStatus(@Param("page") Page<String> page,
                                   @Param("record") CrmFollowUpRecordModulePageSelVo pageSelVo,
                                   @Param("fuzzyMatch") Boolean fuzzyMatch);

    /**
     * 漏斗业务类型
     *
     * @param pageSelVo 查询条件
     * @return 业务类型
     */
    @AccessControl
    Page<String> funnelBusinessType(@Param("page") Page<String> page,
                                    @Param("record") CrmFollowUpRecordModulePageSelVo pageSelVo,
                                    @Param("fuzzyMatch") Boolean fuzzyMatch);
}
