package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmCustomerPoolQueryReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerPoolPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author jiangzc
 * @since 2022-12-27
 */
@Mapper
public interface CrmCustomerPoolMapper extends BaseMapper<CrmCustomerBase> {
    /**
     * 客户池列表
     *
     * @param crmCustomerPoolQueryReqVo 客户池列表查询条件
     * @param page                      page对象
     * @return 满足条件数据数据
     */
    Page<CrmCustomerPoolPageVo> getCustomerPoolList(@Param("record")
                                                    CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo,
                                                    Page<CrmCustomerPoolPageVo> page);


    Page<String> funnelTraceStatus(@Param("record") CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo,
                                   Page<String> stringPage,
                                   @Param("fuzzyMatch") Boolean fuzzyMatch);

    Page<String> funnelCustomerTagName(@Param("record") CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo,
                                       Page<String> stringPage,
                                       @Param("fuzzyMatch") Boolean fuzzyMatch);

    Page<String> funnelBusinessType(@Param("record") CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo,
                                    Page<String> stringPage,
                                    @Param("fuzzyMatch") Boolean fuzzyMatch);

    Page<String> funnelSource(@Param("record") CrmCustomerPoolQueryReqVo crmCustomerPoolQueryReqVo,
                              Page<String> stringPage,
                              @Param("fuzzyMatch") Boolean fuzzyMatch);
}
