package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.vo.resp.CrmRemovalExcessStorageCapacityRespVo;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBasePageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseRecyclePageSelVo;
import com.huake.erp.crm.vo.req.CrmCustomerBaseSelVo;
import com.huake.erp.crm.vo.req.CrmOpenStatSelVo;
import com.huake.erp.crm.vo.req.CrmStorageCapacityCountVo;
import com.huake.erp.crm.vo.req.CustomerOrderExternalReqVo;
import com.huake.erp.crm.vo.resp.CrmCustomerInfoForEnquiryVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmCustomerStatOpenPollRespVo;
import com.huake.erp.crm.vo.resp.CrmStorageCapacityCountRespVo;
import com.huake.erp.crm.vo.resp.CustomerOrderExternalRespVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * 客户基础信息查询
 *
 * @author heyangyang
 * @since 2022-12-01
 */
@Mapper
public interface CrmCustomerBaseMapper extends BaseMapper<CrmCustomerBase> {

    /**
     * 根据主键查询客户基础信息
     *
     * @param customerId 主键id
     * @return 查询的客户基础信息
     */
    CrmCustomerBase selectByPrimaryKey(Long customerId);

    /**
     * 更新客户基础信息
     *
     * @param customerBase 客户基础信息
     * @param ids          客户id集合
     * @return 返回更新的条数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateByPrimaryKeySelective(@Param("record") CrmCustomerBase customerBase,
                                    @Param("customerIds") List<Long> ids);

    /**
     * 客户详情更新客户信息（只是针对客户详情页更新使用）
     *
     * @param crmCustomerBaseUpd 客户基础信息
     * @param ids                客户id集合
     * @return 返回更新的条数
     */
    int updateByPrimaryKeySelectiveTmp(@Param("record") CrmCustomerBase crmCustomerBaseUpd,
                                       @Param("customerIds") List<Long> ids);

    /**
     * 批量更新客户信息
     *
     * @param crmCustomerBases 客户基础信息
     * @return 返回更新的条数
     */
    int batchUpdateByPrimaryKeySelectiveTmp(@Param("records") List<CrmCustomerBase> crmCustomerBases);

    /**
     * 批量更新客户信息
     *
     * @param crmCustomerBases 客户基础信息
     * @return 返回更新的条数
     */
    int batchUpdateImport(@Param("records") List<CrmCustomerBase> crmCustomerBases);

    /**
     * 根据查询条件查询客户基础信息集合
     *
     * @param crmCustomerBaseSelVo 客户基础信息查询条件
     * @return 客户基础信息集合
     */
    List<CrmCustomerBase> selectByCrmCustomerBaseDTO(CrmCustomerBaseSelVo crmCustomerBaseSelVo);

    /**
     * 获取客户列表分页数据
     *
     * @param page 分页信息
     * @param rec  分页查询条件
     * @return 分页返回的客户数据
     */
    Page<CrmCustomerListVo> pageCustomer(Page<CrmCustomerListVo> page, @Param("record") CrmCustomerBasePageSelVo rec);


    /**
     * 获取客户列表分页数据
     *
     * @param page                   分页信息
     * @param crmCustomerBasePageSel 分页查询条件
     * @return 分页返回的客户数据
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<CrmCustomerListVo> dynamicDataPage(Page<CrmCustomerListVo> page,
                                            @Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSel);

    /**
     * 根据条件获取客户数量
     *
     * @param crmCustomerBasePageSel 分页查询条件
     * @return 分页返回的客户数据
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    int selectAuthorityCustomerCount(@Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSel);

    /**
     * 根据查询条件获取客户id数据
     *
     * @param crmCustomerBasePageSel 查询条件
     * @return 分页返回的客户数据
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<Long> selectCustomerIds(@Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSel);

    /**
     * 根据查询条件获取客户id数据
     *
     * @param crmCustomerBasePageSel 查询条件
     * @return 分页返回的客户数据
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Long selectCustomerCount(@Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSel);


    Long selectCustomerIgnoreUserCount(@Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSel);

    /**
     * 分页查询数据
     *
     * @param page          分页信息
     * @param externalReqVo 查询条件
     * @return 分页后的数据
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<CustomerOrderExternalRespVo> externalOrderPage(@Param("page") Page<CrmCustomerListVo> page,
                                                        @Param("record") CustomerOrderExternalReqVo externalReqVo);

    /**
     * 查询客户数据
     *
     * @param externalReqVo 查询条件
     * @return 分页后的数据
     */
    List<CustomerOrderExternalRespVo> externalCustomerPage(@Param("record") CustomerOrderExternalReqVo externalReqVo);

    /**
     * 分页查询数据
     *
     * @param page          分页信息
     * @param externalReqVo 查询条件
     * @return 分页后的数据
     */
    Page<CustomerOrderExternalRespVo> externalCustomerPage(@Param("page") Page<CrmCustomerListVo> page,
                                                           @Param("record") CustomerOrderExternalReqVo externalReqVo);

    /**
     * 回收站列表数据获取
     *
     * @param pageSelVo 查询条件
     * @return 回收站数据
     */
    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<CrmCustomerListVo> recyclePage(@Param("page") Page<CrmCustomerListVo> page,
                                        @Param("record") CrmCustomerBaseRecyclePageSelVo pageSelVo);

    /**
     * 获取组织的公海客户数据
     *
     * @param crmOpenStatSelVo 查询条件
     * @return 返回公海客户数
     */
    Long countOpenStat(CrmOpenStatSelVo crmOpenStatSelVo);

    /**
     * 客户分管人信息
     *
     * @param orgId 组织id
     * @return 客户对应分管人的信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerStatOpenPollRespVo> selectOpenPollCustomer(@Param("orgId") Long orgId);

    /**
     * 用户的库容
     *
     * @param crmStorageCapacityCountVo 查询条件
     * @return 返回用户库容
     */
    List<CrmStorageCapacityCountRespVo> countChargeUser(CrmStorageCapacityCountVo crmStorageCapacityCountVo);

    /**
     * 根据组织获取需要对比的库容信息
     *
     * @param orgId 组织id
     * @return 客户及分管人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmRemovalExcessStorageCapacityRespVo> selectStorageCapacityCustomerByOrgId(
            @Param("orgId") Long orgId);

    /**
     * 根据客户id查询客户信息
     *
     * @param customerIds 客户id集合
     * @return 客户信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerBase> selectCustomerByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 根据条件获取部门信息
     *
     * @param crmCustomerBasePageSel 查询条件
     * @return 返回符合条件的人员信息
     */
    List<Long> getDeptLit(@Param("record") CrmCustomerBasePageSelVo crmCustomerBasePageSel);


    List<Long> openSeaCrmIds(CrmOpenStatSelVo crmOpenStatSelVo);

    /**
     * 更新公海客户状态
     *
     * @param customerIds 释放客户id
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateCustomerOpenPool(@Param("customerIds") List<Long> customerIds);

    /**
     * 批量删除客户
     *
     * @param batchIds 客户id集合
     * @return 删除结果
     */
    int physicsDeleteBatchIds(@Param("ids") List<Long> batchIds);

    /**
     * 批量新增客户
     *
     * @param baseList 批量新增的客户信息
     * @return 新增结果
     */
    int saveCrmBaseBatch(@Param("baseList") List<CrmCustomerBase> baseList);

    @Override
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerBase> selectBatchIds(@Param("coll") Collection<? extends Serializable> idList);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerBase> selectAllNewCustomers(@Param("orgId") Long orgId, @Param("dealStatus") String dealStatus);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerBase> selectCrmListByCustomerCode(@Param("codes") List<String> codes,
                                                      @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerBase> selectCrmListByCustomerName(@Param("names") List<String> names, @Param("recycleType") Integer recycleType,
                                                      @Param("customerStatusLsit") List<Integer> customerStatusLsit,
                                                      @Param("tenantId") Long tenantId, @Param("orgId") Long orgId);

    List<CrmCustomerInfoForEnquiryVo> getCustomerInfoByCustomerName(@Param("customerName") String customerName, @Param("orgId") Long orgId);

    List<CrmCustomerInfoForEnquiryVo> fuzzySearchCustomerInfoByCustomerName(@Param("keyword") String keyword, @Param("orgId") Long orgId);

    long queryCrmDealOrder(@Param("customerId") Long customerId);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerBase> selectImportByCustomerName(@Param("names") List<String> names, @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    Long selectCountByOrgId(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectCustomerIdByOrgId(@Param("pageNum") Long pageNum,
                                       @Param("pageSize") Long pageSize,
                                       @Param("orgId") Long orgId,
                                       @Param("tenantId") Long tenantId);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<String> funnelSource(Page<String> page,
                              @Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSel,
                              @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<String> funnelTraceStatus(Page<String> page,
                                   @Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo,
                                   @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<String> funnelBusinessType(Page<String> page,
                                    @Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo,
                                    @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    Page<String> funnelCustomerTagNames(Page<String> page,
                                        @Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo,
                                        @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> funnelFollowerId(@Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBasePageSelVo,
                                  @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> funnelChargeUser(@Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBaseDynamicDataPageSelVo,
                                  @Param("fuzzyMatch") Boolean fuzzyMatch);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<String> allChargeUserId(@Param("record") CrmCustomerBaseDynamicDataPageSelVo crmCustomerBaseDynamicDataPageSelVo,
                                 @Param("fuzzyMatch") Boolean fuzzyMatch);
}
