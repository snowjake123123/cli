package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wecom.vo.req.ExternalCustomerArchivePageReqVo;
import com.huake.erp.wecom.vo.req.WecomArchiveActiveContactReqVo;
import com.huake.erp.wecom.vo.req.WecomBpArchiveFunnelReqVo;
import com.huake.erp.wecom.vo.req.WecomCustomerArchiveFunnelReqVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerArchiveContactRespVo;
import com.huake.erp.wecom.vo.resp.WecomArchiveActiveContactRespVo;
import com.huake.erp.wecom.vo.resp.WecomArchiveCategoryRespVo;
import com.huake.erp.wecom.vo.resp.WecomCustomerArchivePageRespVo;
import com.huake.erp.wecom.vo.resp.WecomOtherArchivePageRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 企微实时匹配所需的CRM只读查询。
 *
 * <p>手机号保存在联系人联系方式扩展表中，不能只查询客户主表。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface CrmWecomArchiveMapper {

    /**
     * 查询当前数据权限内、手机号匹配的客户档案。
     */
    @DataScope(tableAlias = "scope_user", tableColumn = "user_id")
    List<Map<String, Object>> selectCandidates(@Param("tenantId") Long tenantId,
                                               @Param("orgId") Long orgId,
                                               @Param("mobiles") List<String> mobiles,
                                               @Param("reqVo") PermissionParamVo reqVo);

    /**
     * 后台自动匹配专用查询，不使用登录态DataScope，租户和组织边界由参数显式限定。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Map<String, Object>> selectCandidatesWithoutDataScope(@Param("tenantId") Long tenantId,
                                                               @Param("orgId") Long orgId,
                                                               @Param("mobiles") List<String> mobiles,
                                                               @Param("reqVo") PermissionParamVo reqVo);

    /**
     * 查询指定档案的有效联系人数量。
     */
    @InterceptorIgnore(tenantLine = "true")
    long countArchiveContacts(@Param("tenantId") Long tenantId,
                              @Param("orgId") Long orgId,
                              @Param("moduleName") String moduleName,
                              @Param("archiveId") Long archiveId);

    /**
     * 分页查询指定档案联系人及其与当前企微客户的关联状态。
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<ExternalCustomerArchiveContactRespVo> selectArchiveContacts(
            @Param("page") Page<ExternalCustomerArchiveContactRespVo> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("orgBindId") Long orgBindId,
            @Param("externalCustomerId") Long externalCustomerId,
            @Param("archiveType") String archiveType,
            @Param("moduleName") String moduleName,
            @Param("archiveId") Long archiveId,
            @Param("keyword") String keyword);

    /**
     * 分页查询企微客户可关联的ERP客户档案。
     */
    @DataScope(tableAlias = "scope_user", tableColumn = "user_id")
    Page<WecomCustomerArchivePageRespVo> selectCustomerArchivePage(
            @Param("page") Page<WecomCustomerArchivePageRespVo> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") ExternalCustomerArchivePageReqVo req);

    /**
     * 分页查询企微客户可关联的ERP供货商档案。
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<WecomOtherArchivePageRespVo> selectSupplierArchivePage(
            @Param("page") Page<WecomOtherArchivePageRespVo> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") ExternalCustomerArchivePageReqVo req);

    /**
     * 分页查询企微客户可关联的ERP承运商档案。
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<WecomOtherArchivePageRespVo> selectCarrierArchivePage(
            @Param("page") Page<WecomOtherArchivePageRespVo> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") ExternalCustomerArchivePageReqVo req);

    /**
     * 分页查询企微客户可关联的ERP服务商档案。
     */
    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<WecomOtherArchivePageRespVo> selectProviderArchivePage(
            @Param("page") Page<WecomOtherArchivePageRespVo> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") ExternalCustomerArchivePageReqVo req);

    /**
     * 分页查询档案联系人及其与企微客户的关联状态。
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<WecomArchiveActiveContactRespVo> selectArchiveActiveContactPage(
            @Param("page") Page<WecomArchiveActiveContactRespVo> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("orgBindId") Long orgBindId,
            @Param("externalCustomerId") Long externalCustomerId,
            @Param("archiveType") String archiveType,
            @Param("req") WecomArchiveActiveContactReqVo req);

    /**
     * 查询客户档案动态分管人漏斗候选ID。
     */
    @DataScope(tableAlias = "scope_user", tableColumn = "user_id")
    List<String> selectCustomerArchiveFunnelUserIds(
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") WecomCustomerArchiveFunnelReqVo req);

    /**
     * 查询客户档案动态部门漏斗候选ID。
     */
    @DataScope(tableAlias = "scope_user", tableColumn = "user_id")
    List<String> selectCustomerArchiveFunnelDeptIds(
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") WecomCustomerArchiveFunnelReqVo req);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<SysUser> selectSupplierArchiveChangeUserFunnel(
            @Param("page") Page<SysUser> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") WecomBpArchiveFunnelReqVo req);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<WecomArchiveCategoryRespVo> selectSupplierArchiveCategoryFunnel(
            @Param("page") Page<WecomArchiveCategoryRespVo> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") WecomBpArchiveFunnelReqVo req);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<SysUser> selectCarrierArchiveChangeUserFunnel(
            @Param("page") Page<SysUser> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") WecomBpArchiveFunnelReqVo req);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<WecomArchiveCategoryRespVo> selectCarrierArchiveCategoryFunnel(
            @Param("page") Page<WecomArchiveCategoryRespVo> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") WecomBpArchiveFunnelReqVo req);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<SysUser> selectProviderArchiveChangeUserFunnel(
            @Param("page") Page<SysUser> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") WecomBpArchiveFunnelReqVo req);

    @DataScope(tableAlias = "bcu", tableColumn = "user_id")
    Page<WecomArchiveCategoryRespVo> selectProviderArchiveCategoryFunnel(
            @Param("page") Page<WecomArchiveCategoryRespVo> page,
            @Param("tenantId") Long tenantId,
            @Param("orgId") Long orgId,
            @Param("req") WecomBpArchiveFunnelReqVo req);
}
