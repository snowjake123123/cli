package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.wecom.dto.ArchiveContactPhoneUpdateResult;
import com.huake.erp.wecom.dto.ArchiveContactSnapshot;
import com.huake.erp.wecom.dto.OwnerAssignment;
import com.huake.erp.wecom.dto.OwnerReplacementAssignment;
import com.huake.erp.wecom.vo.req.ExternalCustomerArchivePageReqVo;
import com.huake.erp.wecom.vo.req.WecomArchiveActiveContactReqVo;
import com.huake.erp.wecom.vo.req.WecomBpArchiveFunnelReqVo;
import com.huake.erp.wecom.vo.req.WecomCustomerArchiveFunnelReqVo;
import com.huake.erp.wecom.vo.resp.ArchiveCandidateRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerArchiveContactRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationRespVo;
import com.huake.erp.wecom.vo.resp.ResignationManagedArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomArchiveActiveContactRespVo;
import com.huake.erp.wecom.vo.resp.WecomArchiveCategoryRespVo;
import com.huake.erp.wecom.vo.resp.WecomAssociatedCustomerArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomAssociatedOtherArchiveRespVo;
import com.huake.erp.wecom.vo.resp.WecomCustomerArchivePageRespVo;
import com.huake.erp.wecom.vo.resp.WecomOtherArchivePageRespVo;

import java.util.List;

/**
 * ERP档案域向企微模块提供的实时匹配和分管人更新能力。
 *
 * <p>实现应位于业务模块，企微模块不直接依赖CRM、供应链等具体表结构。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
public interface WecomArchiveFacade {

    /**
     * 使用已获授权的企微客户手机号，实时查询当前ERP组织内的可匹配档案。
     *
     * @param orgId   ERP组织ID
     * @param mobiles 企微客户手机号列表
     * @return 按数据权限过滤后的档案候选
     */
    List<ArchiveCandidateRespVo> findCandidates(Long orgId, List<String> mobiles);

    /**
     * 后台自动匹配专用查询，不依赖登录态数据权限。
     *
     * <p>实现必须显式限定租户、ERP组织和四类档案模块，不能跨租户、跨组织或跨模块返回数据。</p>
     *
     * @param tenantId ERP租户ID
     * @param orgId    ERP组织ID
     * @param mobiles  标准化手机号列表
     * @return 四类档案候选
     */
    List<ArchiveCandidateRespVo> findCandidatesForMatching(
            Long tenantId, Long orgId, List<String> mobiles);

    /**
     * 实时查询当前用户有权操作的指定档案联系人及联系电话。
     */
    ArchiveContactSnapshot getArchiveContact(
            Long tenantId, Long orgId, String archiveType,
            Long archiveId, Long archiveContactId);

    /**
     * 联系人变更事件专用实时快照查询，不执行当前登录用户的数据权限过滤。
     *
     * <p>实现方必须显式校验租户、组织、档案类型和联系人归属；联系人或档案已不可用时返回null。</p>
     */
    ArchiveContactSnapshot getArchiveContactForSync(
            Long tenantId, Long orgId, String moduleName, Long archiveContactId);

    /**
     * 使用企微客户手机号更新指定档案联系人的PHONE字段。
     *
     * <p>该专用更新不发布通用联系人变化事件，由企微关联事务负责失效旧关系。</p>
     */
    ArchiveContactPhoneUpdateResult updateArchiveContactPhone(
            Long tenantId, Long orgId, String archiveType,
            Long archiveId, Long archiveContactId, String phone);

    /**
     * 查询当前用户有权查看的指定档案联系人数量。
     */
    long countArchiveContacts(Long tenantId, Long orgId,
                              String archiveType, Long archiveId);

    /**
     * 分页查询当前用户有权查看的指定档案联系人。
     *
     * <p>实现方需要根据企微客户与档案联系人的有效关系返回关联状态：
     * 0主关联、1普通关联、2未关联。</p>
     */
    Page<ExternalCustomerArchiveContactRespVo> pageArchiveContacts(
            Long tenantId, Long orgId, Long orgBindId, Long externalCustomerId,
            String archiveType, Long archiveId, String keyword,
            Integer pageNum, Integer pageSize);

    /**
     * 按沟通模块客户关联卡片字段组装企微客户的ERP客户档案概览。
     */
    WecomAssociatedCustomerArchiveRespVo buildAssociatedCustomerArchive(
            Long tenantId, Long orgId,
            List<ExternalCustomerRelationRespVo> relations);

    /**
     * 按沟通模块业务伙伴关联卡片字段组装企微客户的ERP档案概览。
     */
    WecomAssociatedOtherArchiveRespVo buildAssociatedOtherArchive(
            Long tenantId, Long orgId, String archiveType,
            List<ExternalCustomerRelationRespVo> relations);

    /**
     * 按沟通模块相同的筛选、数据权限和响应字段分页查询ERP客户档案。
     */
    Page<WecomCustomerArchivePageRespVo> pageCustomerArchives(
            Long tenantId, Long orgId,
            ExternalCustomerArchivePageReqVo req);

    /**
     * 按沟通模块相同的筛选、数据权限和响应字段分页查询ERP业务伙伴档案。
     */
    Page<WecomOtherArchivePageRespVo> pageOtherArchives(
            Long tenantId, Long orgId, String archiveType,
            ExternalCustomerArchivePageReqVo req);

    /**
     * 批量查询离职交接所需的客户档案和当前分管人。
     */
    List<ResignationManagedArchiveRespVo> listManagedCustomerArchives(
            Long tenantId, Long orgId, List<Long> archiveIds,
            Long departedSysUserId);

    /**
     * 分页查询指定ERP档案的联系人，并按企微客户关联状态排序。
     */
    Page<WecomArchiveActiveContactRespVo> pageArchiveActiveContacts(
            Long tenantId, Long orgId, Long orgBindId,
            Long externalCustomerId, String archiveType,
            WecomArchiveActiveContactReqVo req);

    /**
     * 分页查询客户档案动态分管人漏斗。
     */
    Page<SysUser> pageCustomerArchiveUserFunnel(
            Long tenantId, Long orgId,
            WecomCustomerArchiveFunnelReqVo req);

    /**
     * 分页查询客户档案动态部门漏斗。
     */
    Page<SysDept> pageCustomerArchiveDeptFunnel(
            Long tenantId, Long orgId,
            WecomCustomerArchiveFunnelReqVo req);

    /**
     * 分页查询业务伙伴档案动态分管人漏斗。
     */
    Page<SysUser> pageOtherArchiveChangeUserFunnel(
            Long tenantId, Long orgId, String archiveType,
            WecomBpArchiveFunnelReqVo req);

    /**
     * 分页查询业务伙伴档案动态分类漏斗。
     */
    Page<WecomArchiveCategoryRespVo> pageOtherArchiveCategoryFunnel(
            Long tenantId, Long orgId, String archiveType,
            WecomBpArchiveFunnelReqVo req);

    /**
     * 批量校验离职继承后的ERP客户分管人追加是否可执行。
     *
     * <p>实现方必须一次性考虑同一接替人的全部客户，校验客户归属组织、ERP用户状态和
     * 客户库容；本方法只校验，不修改任何档案数据。</p>
     *
     * @param tenantId       ERP租户ID
     * @param orgId          ERP组织ID
     * @param assignments    CUSTOMER档案与目标ERP用户的分配明细
     * @param operatorUserId 发起离职继承的ERP用户ID
     */
    void validateOwnerAssignments(Long tenantId, Long orgId,
                                  List<OwnerAssignment> assignments,
                                  Long operatorUserId);

    /**
     * 按“移除离职人、保留其他人、加入接替人”校验客户库容和分管人规则。
     */
    void validateOwnerReplacements(Long tenantId, Long orgId,
                                   List<OwnerReplacementAssignment> assignments,
                                   Long operatorUserId);

    /**
     * 将已确认绑定的企微跟进人设置为指定ERP档案的分管人。
     *
     * @param tenantId       ERP租户ID
     * @param orgId          ERP组织ID
     * @param archiveType    ERP档案类型
     * @param archiveId      ERP档案ID
     * @param sysUserId      目标ERP分管人用户ID
     * @param operatorUserId 执行该操作的ERP用户ID
     */
    void syncOwner(Long tenantId, Long orgId, String archiveType, Long archiveId,
                   Long sysUserId, Long operatorUserId);

    /**
     * 执行单个ERP客户的离职分管人替换，保留该客户的其他分管人。
     *
     * @return 是否实际移除了离职分管人
     */
    boolean replaceDepartedOwner(Long tenantId, Long orgId, Long archiveId,
                                 Long departedSysUserId, Long takeoverSysUserId,
                                 Long operatorUserId);
}
