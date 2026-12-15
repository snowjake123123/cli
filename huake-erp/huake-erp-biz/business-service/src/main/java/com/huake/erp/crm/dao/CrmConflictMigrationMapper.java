package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.business.api.dto.CrmMergeDto;
import com.huake.erp.crm.entity.CrmMailRelation;
import com.huake.erp.model.system.entity.SysContact;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface CrmConflictMigrationMapper {

    /**
     * 更改客户信息表调整
     *
     * @param tableName   表名
     * @param crmMergeDto 合并数据
     * @param hasOrgId    是否有 org_id 字段
     */
    @InterceptorIgnore(tenantLine = "true")
    void handlerMigrationCustomerInfo(@Param("tableName") String tableName, @Param("crmMergeDto") CrmMergeDto crmMergeDto, @Param("hasOrgId") boolean hasOrgId);

    /**
     * 查询客户联系人迁移数据
     *
     * @param tableName     表名
     * @param idColumn      主键列名
     * @param contactColumn 联系人列名
     * @param crmMergeDto   合并数据
     * @param hasOrgId      是否有 org_id 字段
     * @return 迁移数据
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Map<String, Object>> listMigrationCustomerContact(@Param("tableName") String tableName, @Param("idColumn") String idColumn, @Param("contactColumn") String contactColumn,
                                                           @Param("crmMergeDto") CrmMergeDto crmMergeDto, @Param("hasOrgId") boolean hasOrgId);

    /**
     * 更新客户联系人迁移数据
     *
     * @param tableName     表名
     * @param idColumn      主键列名
     * @param contactColumn 联系人列名
     * @param id            主键id
     * @param customerId    客户id
     * @param contactId     联系人id
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateMigrationCustomerContact(@Param("tableName") String tableName, @Param("idColumn") String idColumn,
                                        @Param("contactColumn") String contactColumn, @Param("id") Long id,
                                        @Param("customerId") Long customerId, @Param("contactId") Long contactId);

    /**
     * 更改客户指定客户迁移数据
     *
     * @param tableName        表名
     * @param crmMergeDto      合并数据
     * @param hasOrgId         是否有 org_id 字段
     * @param customerIdColumn 客户id列名
     */
    @InterceptorIgnore(tenantLine = "true")
    void handlerMigrationCustomerDesignatedClient(@Param("tableName") String tableName, @Param("crmMergeDto") CrmMergeDto crmMergeDto,
                                                  @Param("hasOrgId") boolean hasOrgId, @Param("customerIdColumn") String customerIdColumn);

    /**
     * 更新客户状态
     *
     * @param customerId     客户id
     * @param customerStatus 客户状态
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateDealStatus(@Param("customerId") Long customerId, @Param("customerStatus") int customerStatus);

    /**
     * 查询客户合并邮件关系
     *
     * @param customerIds 客户id列表
     * @return 守护邮件关系列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmMailRelation> selectMergeMailInfo(@Param("customerIds") List<Long> customerIds);

    /**
     * 删除客户合并的邮件关系中间表
     *
     * @param deleteCustomerIdList 要删除的客户邮件信息
     */
    @InterceptorIgnore(tenantLine = "true")
    void deleteMailRelationByIds(@Param("deleteCustomerIdList") List<Long> deleteCustomerIdList);

    /**
     * 查询客户联系人id列表
     *
     * @param customerIdList 客户id列表
     * @return 联系人id列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysContact> getContactByCustomerId(@Param("customerIdList") List<Long> customerIdList);

    /**
     * 更新客户联系人信息
     *
     * @param contactList 联系人列表
     */
    @InterceptorIgnore(tenantLine = "true")
    void updateSysContactInfo(@Param("contactList") List<SysContact> contactList);
}
