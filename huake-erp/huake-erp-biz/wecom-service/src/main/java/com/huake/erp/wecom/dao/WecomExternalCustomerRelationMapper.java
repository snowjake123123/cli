package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.dto.OwnerReconcileItem;
import com.huake.erp.wecom.entity.WecomExternalCustomerRelation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 企微外部联系人与ERP档案关联数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomExternalCustomerRelationMapper extends JhBaseMapper<WecomExternalCustomerRelation> {

    /**
     * 查询外部联系人的全部关联历史。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomExternalCustomerRelation> selectByExternalCustomer(
            @Param("orgBindId") Long orgBindId,
            @Param("externalCustomerId") Long externalCustomerId,
            @Param("tenantId") Long tenantId);

    /**
     * 按档案类型查询外部联系人当前有效关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomExternalCustomerRelation> selectActiveByExternalCustomerAndArchiveType(
            @Param("orgBindId") Long orgBindId,
            @Param("externalCustomerId") Long externalCustomerId,
            @Param("archiveType") String archiveType,
            @Param("tenantId") Long tenantId);

    /**
     * 批量查询当前页外部联系人的全部关联历史。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomExternalCustomerRelation> selectByExternalCustomers(
            @Param("orgBindId") Long orgBindId,
            @Param("externalCustomerIds") List<Long> externalCustomerIds,
            @Param("tenantId") Long tenantId);

    /**
     * 查询指定ERP联系人的全部有效企微关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomExternalCustomerRelation> selectActiveByArchiveContact(
            @Param("archiveContactId") Long archiveContactId,
            @Param("tenantId") Long tenantId);

    /**
     * 查询外部联系人当前有效的CUSTOMER主关联快照。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomExternalCustomerRelation selectActivePrimaryCustomerRelation(
            @Param("orgBindId") Long orgBindId,
            @Param("externalCustomerId") Long externalCustomerId,
            @Param("tenantId") Long tenantId);

    /**
     * 批量查询离职继承预检使用的CUSTOMER主关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomExternalCustomerRelation> selectActivePrimaryCustomerRelations(
            @Param("orgBindId") Long orgBindId,
            @Param("externalCustomerIds") List<Long> externalCustomerIds,
            @Param("tenantId") Long tenantId);

    /**
     * 按ERP客户档案批量查询当前有效的CUSTOMER主关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomExternalCustomerRelation> selectActivePrimaryCustomerRelationsByArchiveIds(
            @Param("orgBindId") Long orgBindId,
            @Param("archiveIds") List<Long> archiveIds,
            @Param("tenantId") Long tenantId);

    /**
     * 按ERP客户和企微跟进员工批量查询当前有效的CUSTOMER主关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomExternalCustomerRelation> selectActivePrimaryCustomerRelationsByArchiveIdsAndInternalUserId(
            @Param("orgBindId") Long orgBindId,
            @Param("archiveIds") List<Long> archiveIds,
            @Param("internalUserId") Long internalUserId,
            @Param("tenantId") Long tenantId);

    /**
     * 按主键查询当前租户关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomExternalCustomerRelation selectByIdAndTenant(
            @Param("relationId") Long relationId,
            @Param("orgBindId") Long orgBindId,
            @Param("tenantId") Long tenantId);

    /**
     * 写入新的关系历史记录。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertRelation(@Param("relation") WecomExternalCustomerRelation relation);

    /**
     * 批量插入外部联系人档案关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertRelationBatch(@Param("relations") List<WecomExternalCustomerRelation> relations);

    /**
     * 重新匹配前批量失效当前有效关系。
     */
    @InterceptorIgnore(tenantLine = "true")
    int invalidateActiveByCustomer(@Param("orgBindId") Long orgBindId,
                                   @Param("externalCustomerId") Long externalCustomerId,
                                   @Param("tenantId") Long tenantId,
                                   @Param("invalidReason") String invalidReason,
                                   @Param("invalidTime") Date invalidTime,
                                   @Param("updateBy") Long updateBy);

    /**
     * 联系方式修改或联系人删除后失效对应有效关系。
     */
    @InterceptorIgnore(tenantLine = "true")
    int invalidateActiveByArchiveContact(@Param("archiveContactId") Long archiveContactId,
                                         @Param("tenantId") Long tenantId,
                                         @Param("invalidReason") String invalidReason,
                                         @Param("invalidTime") Date invalidTime,
                                         @Param("updateBy") Long updateBy);

    /**
     * 按主键批量失效有效关系，避免联系人更新时循环写库。
     */
    @InterceptorIgnore(tenantLine = "true")
    int invalidateActiveByRelationIds(@Param("relationIds") List<Long> relationIds,
                                      @Param("tenantId") Long tenantId,
                                      @Param("invalidReason") String invalidReason,
                                      @Param("invalidTime") Date invalidTime,
                                      @Param("updateBy") Long updateBy);

    /**
     * 同步仍有效关系的档案和联系人展示快照。
     */
    @InterceptorIgnore(tenantLine = "true")
    int refreshActiveSnapshotsByArchiveContact(@Param("archiveContactId") Long archiveContactId,
                                               @Param("tenantId") Long tenantId,
                                               @Param("archiveCode") String archiveCode,
                                               @Param("archiveName") String archiveName,
                                               @Param("archiveContactName") String archiveContactName,
                                               @Param("updateBy") Long updateBy,
                                               @Param("updateTime") Date updateTime);

    /**
     * 手工解除单条有效关系。
     */
    @InterceptorIgnore(tenantLine = "true")
    int invalidateRelation(@Param("relationId") Long relationId,
                           @Param("orgBindId") Long orgBindId,
                           @Param("tenantId") Long tenantId,
                           @Param("invalidReason") String invalidReason,
                           @Param("invalidTime") Date invalidTime,
                           @Param("updateBy") Long updateBy);

    /**
     * 将同一外部联系人、同一档案类型的原主关联降为普通关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    int demotePrimary(@Param("orgBindId") Long orgBindId,
                      @Param("externalCustomerId") Long externalCustomerId,
                      @Param("archiveType") String archiveType,
                      @Param("tenantId") Long tenantId,
                      @Param("updateBy") Long updateBy,
                      @Param("updateTime") Date updateTime);

    /**
     * 将目标有效关系设为主关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    int promotePrimary(@Param("relationId") Long relationId,
                       @Param("orgBindId") Long orgBindId,
                       @Param("tenantId") Long tenantId,
                       @Param("updateBy") Long updateBy,
                       @Param("updateTime") Date updateTime);

    /**
     * 将指定有效主关联降为普通关联。
     */
    @InterceptorIgnore(tenantLine = "true")
    int demoteRelationPrimary(@Param("relationId") Long relationId,
                              @Param("orgBindId") Long orgBindId,
                              @Param("tenantId") Long tenantId,
                              @Param("updateBy") Long updateBy,
                              @Param("updateTime") Date updateTime);

    /**
     * 查询CUSTOMER主关联下所有可追加为ERP分管人的企微跟进人。
     *
     * <p>只要求企微跟进人已由管理员手工匹配ERP用户，不要求员工已完成敏感信息授权
     * 或扫码确认绑定。</p>
     */
    @InterceptorIgnore(tenantLine = "true")
    List<OwnerReconcileItem> selectOwnerReconcileItems(
            @Param("orgBindId") Long orgBindId,
            @Param("tenantId") Long tenantId);
}
