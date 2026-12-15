package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.wecom.dto.ExternalCustomerAccessDto;
import com.huake.erp.wecom.entity.WecomExternalCustomer;
import com.huake.erp.wecom.vo.req.ExternalCustomerPageReqVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 企微外部联系人客户数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomExternalCustomerMapper extends JhBaseMapper<WecomExternalCustomer> {

    /**
     * 按企微跟进员工匹配的 ERP 用户数据范围分页查询外部联系人。
     */
    @DataScope(tableAlias = "scope_user", tableColumn = "user_id")
    Page<WecomExternalCustomer> selectPageByOrgBind(
            Page<WecomExternalCustomer> page,
            @Param("orgBindId") Long orgBindId,
            @Param("corpAppId") Long corpAppId,
            @Param("req") ExternalCustomerPageReqVo req);

    /**
     * 校验当前用户是否可访问指定外部联系人。
     */
    @DataScope(tableAlias = "scope_user", tableColumn = "user_id")
    int countVisibleById(@Param("orgBindId") Long orgBindId,
                         @Param("corpAppId") Long corpAppId,
                         @Param("externalCustomerId") Long externalCustomerId,
                         @Param("req") ExternalCustomerAccessDto req);

    /**
     * 按企微应用和external_userid查询外部联系人镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomExternalCustomer selectByExternalUserId(@Param("corpAppId") Long corpAppId,
                                                 @Param("externalUserId") String externalUserId,
                                                 @Param("tenantId") Long tenantId);

    /**
     * 批量读取离职继承预检使用的外部联系人镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomExternalCustomer> selectByExternalUserIds(
            @Param("corpAppId") Long corpAppId,
            @Param("externalUserIds") List<String> externalUserIds,
            @Param("tenantId") Long tenantId);

    /**
     * 按主键、应用和租户读取外部联系人镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomExternalCustomer selectByIdAndTenant(
            @Param("externalCustomerId") Long externalCustomerId,
            @Param("corpAppId") Long corpAppId,
            @Param("tenantId") Long tenantId);

    /**
     * 按主键和租户读取外部联系人，用于从企微联系人反查唯一有效组织绑定。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomExternalCustomer selectByIdForTenant(
            @Param("externalCustomerId") Long externalCustomerId,
            @Param("tenantId") Long tenantId);

    /**
     * 按主键批量读取企微外部联系人镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomExternalCustomer> selectByIdsForTenant(
            @Param("externalCustomerIds") List<Long> externalCustomerIds,
            @Param("corpAppId") Long corpAppId,
            @Param("tenantId") Long tenantId);

    /**
     * 按企微客户备注手机号查询当前有效外部联系人，用于ERP联系人变更后的自动关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomExternalCustomer> selectActiveByMobiles(
            @Param("corpAppId") Long corpAppId,
            @Param("mobiles") List<String> mobiles,
            @Param("tenantId") Long tenantId);

    /**
     * 显式插入企微外部联系人镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertExternalCustomer(@Param("customer") WecomExternalCustomer customer);

    /**
     * 按主键、应用和租户更新企微外部联系人镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateExternalCustomer(@Param("customer") WecomExternalCustomer customer);

    /**
     * 全量同步成功后，将本次未出现的外部联系人标记为失效。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markMissingInactive(@Param("corpAppId") Long corpAppId,
                            @Param("tenantId") Long tenantId,
                            @Param("syncTaskId") Long syncTaskId,
                            @Param("updateBy") Long updateBy,
                            @Param("updateTime") java.util.Date updateTime);
}
