package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.vo.req.SysContactEmailVo;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.SysContactSimpleVo;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 客户联系人信息表(SysCustomerContact)表数据库访问层
 *
 * @author kimi
 * @since 2022-11-29
 */
@Mapper
public interface SysContactMapper extends JhBaseMapper<SysContact> {

    /**
     * 通过ID查询单条数据
     *
     * @param contactId 主键
     * @return 实例对象
     */
    @InterceptorIgnore(tenantLine = "true")
    SysContactVo getContactOne(@Param("contactId") Long contactId);

    /**
     * 按联系人id查询快照所需的轻量联系人信息
     *
     * @param contactId 联系人id
     * @return 联系人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    SysContact getSimpleContactOne(@Param("contactId") Long contactId);

    /**
     * 通过模块id查询列表
     *
     * @param moduleId 模块id
     * @param status   状态
     * @return 实例对象
     */
    List<SysContactVo> getContactList(@Param("moduleId") Long moduleId, @Param("status") Integer status);

    /**
     * 通过模块id集合查询列表
     *
     * @param moduleIds 模块ids
     * @return 实例对象
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysContactVo> getContactListByModuleIds(@Param("moduleIds") List<Long> moduleIds);

    List<SysContactVo> getEnableContactListByModuleIds(@Param("moduleIds") List<Long> moduleIds);


    /**
     * 查询联系人简单信息 ps:只查询联系人名称和id
     *
     * @param moduleIds 模块ids
     * @return #{@link SysContactSimpleVo}
     */
    List<SysContactSimpleVo> getSimpleContactByModuleIds(@Param("moduleIds") List<Long> moduleIds);

    /**
     * 通过联系人邮箱查询档案联系人 包括客户、供货商、承运商、业务伙伴
     *
     * @param fromAddress 邮箱号
     * @param orgId       组织id
     * @return #{@link SysContact}
     */
    List<SysContact> searchMailFromArchivesInfo(@Param("mails") Set<String> fromAddress, @Param("orgId") Long orgId);

    /**
     * 查询
     *
     * @param idList id
     * @return long
     */
    @InterceptorIgnore(tenantLine = "true")
    Long getQuoteCount(@Param("idList") List<Long> idList);

    /**
     * 新增数据
     *
     * @param contacts 联系人集合
     * @return 是否成功
     */
    int insertBatch(@Param("contacts") Collection<SysContact> contacts);

    /**
     * 根据条件查询联系人信息
     *
     * @param sysContactEmailVo 查询条件
     * @return 联系人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysContact> getContactByEmails(SysContactEmailVo sysContactEmailVo);

    /**
     * 根据联系邮箱及类型查询联系人信息
     *
     * @param commonEmailList 联系邮箱集合
     * @param orgId           组织id
     * @return 符合条件的联系人信息
     */
    List<SysContact> searchContactByMails(@Param("mailList") Set<String> commonEmailList,
                                          @Param("orgId") Long orgId);

    /**
     * 根据联系邮箱及类型查询联系人信息
     *
     * @param mailSuffixList 联系邮箱尾缀集合
     * @return 符合条件的联系人信息
     */
    List<SysContact> searchContactByMailDomain(@Param("mailSuffixList") List<String> mailSuffixList,
                                               @Param("orgId") Long orgId);


    int physicsDeleteByModuleIds(@Param("moduleIds") List<Long> moduleIds);

    Long customerCheckMail(@Param("contactId") Long contactId,
                           @Param("orgId") Long orgId,
                           @Param("commonMail") String commonMail,
                           @Param("alternativeMail") String alternativeMail,
                           @Param("moduleName") String moduleName);

    Long singleCustomerCheckMail(@Param("moduleId") Long moduleId,
                                 @Param("contactId") Long contactId,
                                 @Param("orgId") Long orgId,
                                 @Param("commonMail") String commonMail,
                                 @Param("alternativeMail") String alternativeMail,
                                 @Param("moduleName") String moduleName);
    Set<Long> getRecycleCustomerIds(@Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    Long countCommonMailSuffixCustomers(@Param("moduleId") Long moduleId,
                                        @Param("contactId") Long contactId,
                                        @Param("mailSuffix") String mailSuffix,
                                        @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    void updateBatchContacts(@Param("contactList") List<SysContact> contactList);

//    int batchReplaceImportVo(@Param("contacts") List<SysContact> contacts);

    @InterceptorIgnore(tenantLine = "true")
    Set<String> getAllTenContactMails();

    @MapKey("customerCode")
    List<Map<String, Object>> getMailDuplicationCustomerCode(@Param("moduleId") Long moduleId,
                                                             @Param("mail") String mail,
                                                             @Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysContact> getDuplicationContact(@Param("moduleId") Long moduleId);

    @InterceptorIgnore(tenantLine = "true")
    Long getFirstModuleIdByEmail(@Param("mail") String mail, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysContact> getExistMailContactByModuleIds(@Param("moduleIds") List<Long> moduleIds, @Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    String getCrmConflictFields(@Param("orgId") Long orgId);
}

