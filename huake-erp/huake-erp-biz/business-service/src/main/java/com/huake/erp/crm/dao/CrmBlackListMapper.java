package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmBlackList;
import com.huake.erp.crm.vo.req.CrmBlacklistQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmBlackListPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2022-12-01
 */
@Mapper
public interface CrmBlackListMapper extends BaseMapper<CrmBlackList> {

    /**
     * 查询黑名单关联列表
     *
     * @param crmBlackListReqVo 公海池查询列表入参实体类
     * @param page              分页信息
     * @return 黑名单
     */
    Page<CrmBlackListPageVo> selectBlackListOfPage(
            @Param("record") CrmBlacklistQueryReqVo crmBlackListReqVo,
            Page<CrmBlackListPageVo> page);

    /**
     * 根据客户id删除黑名单
     *
     * @param customerIds 客户id
     */
    void deleteByCustomerIds(@Param("customerIds") List<Long> customerIds);

    Page<String> funnelSource(@Param("record") CrmBlacklistQueryReqVo crmBlacklistQueryReqVo, Page<String> stringPage,
                              @Param("fuzzyMatch") Boolean fuzzyMatch);

    Page<String> funnelTraceStatus(@Param("record") CrmBlacklistQueryReqVo crmBlacklistQueryReqVo, Page<String> stringPage,
                                   @Param("fuzzyMatch") Boolean fuzzyMatch);

    Page<String> funnelBusinessType(@Param("record") CrmBlacklistQueryReqVo crmBlacklistQueryReqVo, Page<String> stringPage,
                                    @Param("fuzzyMatch") Boolean fuzzyMatch);

    Page<String> funnelCustomerTagName(@Param("record") CrmBlacklistQueryReqVo crmBlacklistQueryReqVo,
                                       Page<String> stringPage,
                                       @Param("fuzzyMatch") Boolean fuzzyMatch);
}
