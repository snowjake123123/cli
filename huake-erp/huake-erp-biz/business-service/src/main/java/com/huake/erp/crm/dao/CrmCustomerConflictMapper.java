package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmCustomerConflictReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerConflictPageVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CrmCustomerConflictMapper extends BaseMapper<CrmCustomerBase> {

    /**
     * 返回团队数据
     *
     * @param page                           分页新
     * @param crmConflictDifferentiatedReqVo 查询条件
     * @return 团队冲突查询的数据
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<CrmCustomerConflictPageVo> pageTeamCrmCustomerConflictPageVo(
            @Param("page") Page<CrmCustomerListVo> page,
            @Param("record") CrmCustomerConflictReqVo crmConflictDifferentiatedReqVo);

    @DataScope(tableAlias = "cus", tableColumn = "user_id")
    Page<CrmCustomerConflictPageVo> mergePage(@Param("page") Page<CrmCustomerListVo> page, @Param("record") CrmCustomerConflictReqVo reqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<String> selectPrivateUserId(@Param("record") CrmCustomerConflictReqVo crmConflictDifferentiatedReqVo);

    @InterceptorIgnore(tenantLine = "true")
    List<String> selectOpenDeptId(@Param("record") CrmCustomerConflictReqVo queryVo);

    @InterceptorIgnore(tenantLine = "true")
    Page<String> funnelTraceStatus(@Param("page") Page<String> stringPage,
                                   @Param("record") CrmCustomerConflictReqVo reqVo,
                                   @Param("fuzzyMatch") Boolean fuzzyMatch);

    /**
     * 获取客户数量
     *
     * @param queryVo            查询条件
     * @param existsOpenCustomer 是否存在公开客户
     * @return 非公开客户数量
     */
    @InterceptorIgnore(tenantLine = "true")
    Integer countOtherCustomerCount(@Param("record") CrmCustomerConflictReqVo queryVo, @Param("existsOpenCustomer") boolean existsOpenCustomer);

    /**
     * 更新线索信息调整
     *
     * @param mergeCustomerId  被合并客户
     * @param retainCustomerId 保留客户
     */
    void updateCustomerInfo(@Param("mergeCustomerId") Long mergeCustomerId, @Param("retainCustomerId") Long retainCustomerId);
}
