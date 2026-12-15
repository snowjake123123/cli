package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomExternalCustomerMapper;
import com.huake.erp.wecom.dao.WecomExternalCustomerRelationMapper;
import com.huake.erp.wecom.dao.WecomOrgBindMapper;
import com.huake.erp.wecom.dto.ArchiveContactSnapshot;
import com.huake.erp.wecom.entity.WecomExternalCustomer;
import com.huake.erp.wecom.entity.WecomExternalCustomerRelation;
import com.huake.erp.wecom.entity.WecomOrgBind;
import com.huake.erp.wecom.vo.req.ExternalCustomerRelationCreateReqVo;
import com.huake.erp.wecom.vo.resp.ArchiveCandidateRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerArchiveContactRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationGroupRespVo;
import com.huake.erp.wecom.vo.resp.ExternalCustomerRelationRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 企微外部联系人与ERP四类档案持久化关联服务。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Service
public class WecomExternalCustomerRelationService {

    private static final String INVALID_REASON_REMATCH = "外部联系人手机号变化或用户重新匹配";
    private static final String INVALID_REASON_MANUAL_REMOVE = "用户手工解除关联";
    private static final String INVALID_REASON_CONTACT_CHANGED = "ERP档案联系人联系方式已变更或联系人已删除";
    private static final String INVALID_REASON_WECOM_PHONE_UPDATE = "企微手工关联更新ERP档案联系人电话";

    @Resource
    private WecomExternalCustomerRelationMapper relationMapper;
    @Resource
    private WecomArchiveFacade archiveFacade;
    @Resource
    private WecomExternalCustomerMapper externalCustomerMapper;
    @Resource
    private WecomOrgBindMapper orgBindMapper;

    /**
     * 查询外部联系人的有效关系及历史关系。
     */
    public List<ExternalCustomerRelationRespVo> listRelations(
            WecomOrgBind orgBind, Long externalCustomerId) {
        return relationMapper.selectByExternalCustomer(
                        orgBind.getOrgBindId(), externalCustomerId, orgBind.getTenantId())
                .stream().map(item -> toVo(item)).toList();
    }

    /**
     * 按档案类型查询当前有效关系，并区分唯一主关联和普通关联。
     */
    public ExternalCustomerRelationGroupRespVo getRelationsByArchiveType(
            WecomOrgBind orgBind, Long externalCustomerId, String archiveTypeValue) {
        WecomConstants.ArchiveType archiveType =
                WecomConstants.ArchiveType.fromValue(archiveTypeValue);
        List<WecomExternalCustomerRelation> relations = listActiveRelationsByArchiveType(
                orgBind, externalCustomerId, archiveType.getValue());
        List<WecomExternalCustomerRelation> primaryRelations =
                requireAtMostOnePrimaryRelation(
                        orgBind, externalCustomerId, archiveType.getValue(), relations);

        ExternalCustomerRelationGroupRespVo result =
                new ExternalCustomerRelationGroupRespVo();
        result.setArchiveType(archiveType.getValue());
        if (!primaryRelations.isEmpty()) {
            WecomExternalCustomerRelation primaryRelation = primaryRelations.get(0);
            result.setPrimaryRelation(toVo(primaryRelation));
            result.setPrimaryAssociatedContactCount(archiveFacade.countArchiveContacts(
                    orgBind.getTenantId(), orgBind.getOrgId(),
                    archiveType.getValue(), primaryRelation.getArchiveId()));
        }
        result.setNormalRelations(relations.stream()
                .filter(item -> WecomConstants.ExternalRelationPrimaryStatus.NORMAL.getValue()
                        .equals(item.getPrimaryStatus()))
                .map(this::toVo)
                .toList());
        return result;
    }

    /**
     * 查询指定档案类型的当前有效关系。
     */
    public List<ExternalCustomerRelationRespVo> listActiveRelationVosByArchiveType(WecomOrgBind orgBind, Long externalCustomerId, String archiveTypeValue) {
        List<WecomExternalCustomerRelation> relations = listActiveRelationsByArchiveType(orgBind, externalCustomerId, archiveTypeValue);
        requireAtMostOnePrimaryRelation(orgBind, externalCustomerId, archiveTypeValue, relations);
        return relations.stream().map(this::toVo).toList();
    }

    /**
     * 分页查询指定档案类型下唯一主关联档案的联系人。
     */
    public Page<ExternalCustomerArchiveContactRespVo> pagePrimaryArchiveContacts(
            WecomOrgBind orgBind, Long externalCustomerId, String archiveTypeValue,
            String keyword, Integer pageNum, Integer pageSize) {
        WecomExternalCustomerRelation primaryRelation = requireActivePrimaryRelation(orgBind, externalCustomerId, archiveTypeValue);
        return archiveFacade.pageArchiveContacts(
                orgBind.getTenantId(), orgBind.getOrgId(), orgBind.getOrgBindId(),
                externalCustomerId, primaryRelation.getArchiveType(),
                primaryRelation.getArchiveId(), keyword, pageNum, pageSize);
    }

    /**
     * 批量查询当前页外部联系人的关联关系，避免分页结果逐行访问数据库。
     */
    public Map<Long, List<ExternalCustomerRelationRespVo>> listRelationsByCustomers(
            WecomOrgBind orgBind, List<Long> externalCustomerIds) {
        if (externalCustomerIds == null || externalCustomerIds.isEmpty()) {
            return Map.of();
        }
        return relationMapper.selectByExternalCustomers(
                        orgBind.getOrgBindId(), externalCustomerIds, orgBind.getTenantId())
                .stream()
                .collect(Collectors.groupingBy(
                        WecomExternalCustomerRelation::getExternalCustomerId,
                        LinkedHashMap::new,
                        Collectors.mapping(this::toVo, Collectors.toList())));
    }

    /**
     * 查询外部联系人当前有效的 CUSTOMER 主关联。
     *
     * @param orgBind            组织绑定
     * @param externalCustomerId 外部联系人镜像 ID
     * @return CUSTOMER 主关联
     */
    public WecomExternalCustomerRelation requireActivePrimaryCustomerRelation(
            WecomOrgBind orgBind, Long externalCustomerId) {
        try {
            return requireActivePrimaryRelation(
                    orgBind, externalCustomerId,
                    WecomConstants.ArchiveType.CUSTOMER.getValue());
        } catch (ServiceException exception) {
            if (exception.getResultCode() != null
                    && exception.getResultCode().getCode()
                    == WecomErrorCode.ARCHIVE_PRIMARY_RELATION_REQUIRED.getCode()) {
                throw new ServiceException(
                        WecomErrorCode.OWNER_SYNC_PRIMARY_RELATION_REQUIRED);
            }
            throw exception;
        }
    }

    /**
     * 获取指定档案类型下唯一有效主关联。
     */
    private WecomExternalCustomerRelation requireActivePrimaryRelation(WecomOrgBind orgBind, Long externalCustomerId, String archiveTypeValue) {
        WecomConstants.ArchiveType archiveType = WecomConstants.ArchiveType.fromValue(archiveTypeValue);
        List<WecomExternalCustomerRelation> primaryRelations = requireAtMostOnePrimaryRelation(orgBind, externalCustomerId, archiveType.getValue(),
                listActiveRelationsByArchiveType(orgBind, externalCustomerId, archiveType.getValue()));
        if (primaryRelations.isEmpty()) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_PRIMARY_RELATION_REQUIRED);
        }
        return primaryRelations.get(0);
    }

    private List<WecomExternalCustomerRelation> requireAtMostOnePrimaryRelation(
            WecomOrgBind orgBind, Long externalCustomerId, String archiveType,
            List<WecomExternalCustomerRelation> relations) {
        List<WecomExternalCustomerRelation> primaryRelations = relations.stream()
                .filter(item -> WecomConstants.ExternalRelationPrimaryStatus.PRIMARY
                        .getValue().equals(item.getPrimaryStatus()))
                .toList();
        if (primaryRelations.size() > 1) {
            log.error("企微客户同档案类型存在多条有效主关联，orgBindId = {}, externalCustomerId = {}, archiveType = {}, count = {}",
                    orgBind.getOrgBindId(), externalCustomerId,
                    archiveType, primaryRelations.size());
            throw new ServiceException(WecomErrorCode.ARCHIVE_PRIMARY_RELATION_CONFLICT);
        }
        return primaryRelations;
    }

    private List<WecomExternalCustomerRelation> listActiveRelationsByArchiveType(
            WecomOrgBind orgBind, Long externalCustomerId, String archiveTypeValue) {
        WecomConstants.ArchiveType archiveType = WecomConstants.ArchiveType.fromValue(archiveTypeValue);
        return relationMapper.selectActiveByExternalCustomerAndArchiveType(
                orgBind.getOrgBindId(), externalCustomerId,
                archiveType.getValue(), orgBind.getTenantId());
    }

    /**
     * 根据当前备注手机号自动重算四类档案关系。
     *
     * <p>每类仅一个候选时自动设为主关联；同类存在多个候选时全部建立普通关联，
     * 等待用户手工指定主关联。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public List<ExternalCustomerRelationRespVo> rematch(WecomOrgBind orgBind, WecomExternalCustomer customer) {
        Date now = new Date();
        relationMapper.invalidateActiveByCustomer(
                orgBind.getOrgBindId(), customer.getExternalCustomerId(), orgBind.getTenantId(),
                INVALID_REASON_REMATCH, now, CommonConstants.SYSTEM_BY);

        List<String> mobiles = customerMobiles(customer);
        if (mobiles.isEmpty()) {
            return listRelations(orgBind, customer.getExternalCustomerId());
        }
        List<ArchiveCandidateRespVo> candidates = deduplicate(archiveFacade.findCandidatesForMatching(orgBind.getTenantId(), orgBind.getOrgId(), mobiles));
        Map<String, List<ArchiveCandidateRespVo>> byType = new LinkedHashMap<>();
        for (ArchiveCandidateRespVo candidate : candidates) {
            WecomConstants.ArchiveType type =
                    WecomConstants.ArchiveType.fromValue(candidate.getArchiveType());
            byType.computeIfAbsent(type.getValue(), key -> new ArrayList<>()).add(candidate);
        }
        List<WecomExternalCustomerRelation> newRelations = new ArrayList<>();
        for (Map.Entry<String, List<ArchiveCandidateRespVo>> entry : byType.entrySet()) {
            boolean uniqueInType = entry.getValue().size() == 1;
            for (ArchiveCandidateRespVo candidate : entry.getValue()) {
                newRelations.add(buildRelation(orgBind, customer.getExternalCustomerId(), candidate,
                        WecomConstants.ExternalRelationSource.AUTO_MOBILE,
                        uniqueInType
                                ? WecomConstants.ExternalRelationPrimaryStatus.PRIMARY
                                : WecomConstants.ExternalRelationPrimaryStatus.NORMAL,
                        CommonConstants.SYSTEM_BY, now));
            }
        }
        if (!newRelations.isEmpty()) {
            try {
                relationMapper.insertRelationBatch(newRelations);
            } catch (DuplicateKeyException duplicate) {
                log.warn("企微外部联系人档案关系批量写入发生并发重复，orgBindId = {}, externalCustomerId = {}",
                        orgBind.getOrgBindId(), customer.getExternalCustomerId());
                throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_ALREADY_EXISTS, duplicate);
            }
        }
        log.info("企微外部联系人自动匹配完成，orgBindId = {}, externalCustomerId = {}, candidateCount = {}",
                orgBind.getOrgBindId(), customer.getExternalCustomerId(), candidates.size());
        return listRelations(orgBind, customer.getExternalCustomerId());
    }

    /**
     * 用户从受数据权限保护的候选列表中手工建立关系。
     */
    @Transactional(rollbackFor = Exception.class)
    public ExternalCustomerRelationRespVo associate(
            WecomOrgBind orgBind, WecomExternalCustomer customer,
            ExternalCustomerRelationCreateReqVo req,
            ArchiveContactSnapshot selectedContact,
            String normalizedMobile) {
        WecomConstants.ArchiveType archiveType =
                WecomConstants.ArchiveType.fromValue(req.getArchiveType());
        if (!archiveType.getValue().equals(selectedContact.getArchiveType())
                || !req.getArchiveId().equals(selectedContact.getArchiveId())
                || !req.getArchiveContactId().equals(
                selectedContact.getArchiveContactId())) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_CONTACT_NOT_FOUND_OR_INVALID);
        }
        ArchiveCandidateRespVo selected = new ArchiveCandidateRespVo();
        selected.setArchiveType(selectedContact.getArchiveType());
        selected.setArchiveId(selectedContact.getArchiveId());
        selected.setArchiveContactId(selectedContact.getArchiveContactId());
        selected.setArchiveCode(selectedContact.getArchiveCode());
        selected.setArchiveName(selectedContact.getArchiveName());
        selected.setArchiveContactName(selectedContact.getArchiveContactName());
        selected.setNormalizedMatchedMobile(normalizedMobile);

        List<WecomExternalCustomerRelation> current = relationMapper.selectByExternalCustomer(
                orgBind.getOrgBindId(), customer.getExternalCustomerId(), orgBind.getTenantId());
        WecomExternalCustomerRelation existing = current.stream()
                .filter(this::isActive)
                .filter(item -> archiveType.getValue().equals(item.getArchiveType()))
                .filter(item -> req.getArchiveId().equals(item.getArchiveId()))
                .filter(item -> req.getArchiveContactId().equals(item.getArchiveContactId()))
                .findFirst().orElse(null);
        if (existing != null) {
            return toVo(existing);
        }
        boolean hasSameType = current.stream().filter(this::isActive)
                .anyMatch(item -> archiveType.getValue().equals(item.getArchiveType()));
        WecomExternalCustomerRelation relation = insertRelation(
                orgBind, customer.getExternalCustomerId(), selected,
                WecomConstants.ExternalRelationSource.MANUAL,
                hasSameType
                        ? WecomConstants.ExternalRelationPrimaryStatus.NORMAL
                        : WecomConstants.ExternalRelationPrimaryStatus.PRIMARY,
                currentOperator(), new Date());
        return toVo(relation);
    }

    /**
     * 企微手工关联更新档案联系人电话前，显式失效该联系人的旧关系。
     */
    public void invalidateForAssociationPhoneUpdate(
            Long archiveContactId, Long tenantId) {
        relationMapper.invalidateActiveByArchiveContact(
                archiveContactId, tenantId,
                INVALID_REASON_WECOM_PHONE_UPDATE,
                new Date(), currentOperator());
    }

    /**
     * 手工解除单条有效关系，历史记录仍保留。
     */
    @Transactional(rollbackFor = Exception.class)
    public void removeRelation(WecomOrgBind orgBind, Long externalCustomerId, Long relationId) {
        WecomExternalCustomerRelation relation = requireRelation(orgBind, externalCustomerId, relationId);
        if (!isActive(relation)) {
            return;
        }
        int updated = relationMapper.invalidateRelation(
                relationId, orgBind.getOrgBindId(), orgBind.getTenantId(),
                INVALID_REASON_MANUAL_REMOVE, new Date(), currentOperator());
        if (updated == 0) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_STATUS_INVALID);
        }
    }

    /**
     * 将指定关系设置为该外部联系人在对应档案类型下的唯一主关联。
     */
    @Transactional(rollbackFor = Exception.class)
    public void setPrimary(WecomOrgBind orgBind, Long externalCustomerId, Long relationId) {
        WecomExternalCustomerRelation relation = requireActiveRelation(
                orgBind, externalCustomerId, relationId);
        if (WecomConstants.ExternalRelationPrimaryStatus.PRIMARY.getValue()
                .equals(relation.getPrimaryStatus())) {
            return;
        }
        Date now = new Date();
        Long operator = currentOperator();
        relationMapper.demotePrimary(orgBind.getOrgBindId(), externalCustomerId,
                relation.getArchiveType(), orgBind.getTenantId(), operator, now);
        if (relationMapper.promotePrimary(
                relationId, orgBind.getOrgBindId(), orgBind.getTenantId(), operator, now) == 0) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_STATUS_INVALID);
        }
    }

    /**
     * 取消指定关系的主关联状态，关系本身继续有效。
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelPrimary(
            WecomOrgBind orgBind, Long externalCustomerId, Long relationId) {
        WecomExternalCustomerRelation relation = requireActiveRelation(
                orgBind, externalCustomerId, relationId);
        if (!WecomConstants.ExternalRelationPrimaryStatus.PRIMARY.getValue()
                .equals(relation.getPrimaryStatus())) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_STATUS_INVALID);
        }
        if (relationMapper.demoteRelationPrimary(
                relationId, orgBind.getOrgBindId(), orgBind.getTenantId(),
                currentOperator(), new Date()) == 0) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_STATUS_INVALID);
        }
    }

    /**
     * 查询指定档案类型的当前主关联，不存在时返回null。
     */
    public WecomExternalCustomerRelation findActivePrimaryRelation(
            WecomOrgBind orgBind, Long externalCustomerId,
            String archiveTypeValue) {
        List<WecomExternalCustomerRelation> relations =
                listActiveRelationsByArchiveType(
                        orgBind, externalCustomerId, archiveTypeValue);
        List<WecomExternalCustomerRelation> primaryRelations =
                requireAtMostOnePrimaryRelation(
                        orgBind, externalCustomerId,
                        WecomConstants.ArchiveType.fromValue(archiveTypeValue)
                                .getValue(),
                        relations);
        return primaryRelations.isEmpty() ? null : primaryRelations.get(0);
    }

    /**
     * 查询并校验单条有效关系。
     */
    public WecomExternalCustomerRelation requireActiveRelation(
            WecomOrgBind orgBind, Long externalCustomerId, Long relationId) {
        WecomExternalCustomerRelation relation = requireRelation(
                orgBind, externalCustomerId, relationId);
        if (!isActive(relation)) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_STATUS_INVALID);
        }
        return relation;
    }

    /**
     * ERP联系人变化事件在原事务提交后调用，跨租户显式失效关系。
     */
    public void invalidateByArchiveContact(Long archiveContactId, Long tenantId) {
        if (archiveContactId == null || tenantId == null) {
            return;
        }
        int count = relationMapper.invalidateActiveByArchiveContact(
                archiveContactId, tenantId, INVALID_REASON_CONTACT_CHANGED,
                new Date(), CommonConstants.SYSTEM_BY);
        if (count > 0) {
            log.info("ERP档案联系人变化后已失效企微客户关联，archiveContactId = {}, tenantId = {}, relationCount = {}",
                    archiveContactId, tenantId, count);
        }
    }

    /**
     * ERP联系人新增或修改后，按当前PHONE字段同步企微客户关联。
     *
     * <p>号码未变化的有效关系保留并刷新展示快照；号码变化时仅失效旧关系，
     * 再以新的号码自动匹配当前组织已激活企微应用下的外部联系人。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public void syncByArchiveContact(Long archiveContactId, Long tenantId,
                                     Long orgId, String moduleName) {
        if (archiveContactId == null || tenantId == null || orgId == null) {
            return;
        }
        ArchiveContactSnapshot contact = archiveFacade.getArchiveContactForSync(
                tenantId, orgId, moduleName, archiveContactId);
        if (contact == null) {
            invalidateByArchiveContact(archiveContactId, tenantId);
            return;
        }
        List<WecomExternalCustomerRelation> activeRelations =
                relationMapper.selectActiveByArchiveContact(archiveContactId, tenantId);
        Set<String> phoneVariants = mobileVariants(contact.getPhone());
        if (phoneVariants.isEmpty()) {
            invalidateByArchiveContact(archiveContactId, tenantId);
            return;
        }
        Date now = new Date();
        List<Long> staleRelationIds = activeRelations.stream()
                .filter(item -> !hasSameMobile(item.getMatchedMobile(), phoneVariants))
                .map(WecomExternalCustomerRelation::getRelationId)
                .toList();
        if (!staleRelationIds.isEmpty()) {
            relationMapper.invalidateActiveByRelationIds(staleRelationIds, tenantId,
                    INVALID_REASON_CONTACT_CHANGED, now, CommonConstants.SYSTEM_BY);
        }
        relationMapper.refreshActiveSnapshotsByArchiveContact(archiveContactId, tenantId,
                contact.getArchiveCode(), contact.getArchiveName(), contact.getArchiveContactName(),
                CommonConstants.SYSTEM_BY, now);

        WecomOrgBind orgBind = orgBindMapper.selectActiveByOrgIdAndTenant(orgId, tenantId);
        if (orgBind == null) {
            return;
        }
        List<WecomExternalCustomer> matchedCustomers = externalCustomerMapper.selectActiveByMobiles(
                orgBind.getCorpAppId(), new ArrayList<>(phoneVariants), tenantId);
        if (matchedCustomers.isEmpty()) {
            return;
        }
        Map<Long, WecomExternalCustomer> customerById = matchedCustomers.stream()
                .collect(Collectors.toMap(WecomExternalCustomer::getExternalCustomerId,
                        item -> item, (left, right) -> left, LinkedHashMap::new));
        List<WecomExternalCustomerRelation> currentRelations = relationMapper.selectByExternalCustomers(
                orgBind.getOrgBindId(), new ArrayList<>(customerById.keySet()), tenantId);
        Map<Long, List<WecomExternalCustomerRelation>> relationsByCustomer = currentRelations.stream()
                .collect(Collectors.groupingBy(WecomExternalCustomerRelation::getExternalCustomerId,
                        LinkedHashMap::new, Collectors.toList()));
        List<WecomExternalCustomerRelation> newRelations = new ArrayList<>();
        for (WecomExternalCustomer customer : customerById.values()) {
            List<WecomExternalCustomerRelation> customerRelations = relationsByCustomer
                    .getOrDefault(customer.getExternalCustomerId(), List.of());
            String matchedMobile = findMatchedMobile(customer, phoneVariants);
            if (matchedMobile.isBlank()) {
                continue;
            }
            boolean exists = customerRelations.stream().anyMatch(item ->
                    isActive(item)
                            && Objects.equals(contact.getArchiveType(), item.getArchiveType())
                            && Objects.equals(contact.getArchiveId(), item.getArchiveId())
                            && Objects.equals(archiveContactId, item.getArchiveContactId())
                            && hasSameMobile(item.getMatchedMobile(), mobileVariants(matchedMobile)));
            if (exists) {
                continue;
            }
            boolean hasSameType = customerRelations.stream().anyMatch(item ->
                    isActive(item) && Objects.equals(contact.getArchiveType(), item.getArchiveType()));
            ArchiveCandidateRespVo candidate = new ArchiveCandidateRespVo();
            candidate.setArchiveType(contact.getArchiveType());
            candidate.setArchiveId(contact.getArchiveId());
            candidate.setArchiveContactId(archiveContactId);
            candidate.setArchiveCode(contact.getArchiveCode());
            candidate.setArchiveName(contact.getArchiveName());
            candidate.setArchiveContactName(contact.getArchiveContactName());
            candidate.setNormalizedMatchedMobile(matchedMobile);
            newRelations.add(buildRelation(orgBind, customer.getExternalCustomerId(), candidate,
                    WecomConstants.ExternalRelationSource.AUTO_MOBILE,
                    hasSameType ? WecomConstants.ExternalRelationPrimaryStatus.NORMAL
                            : WecomConstants.ExternalRelationPrimaryStatus.PRIMARY,
                    CommonConstants.SYSTEM_BY, now));
        }
        if (newRelations.isEmpty()) {
            return;
        }
        try {
            relationMapper.insertRelationBatch(newRelations);
        } catch (DuplicateKeyException exception) {
            log.warn("ERP联系人同步企微客户关联发生并发重复，archiveContactId = {}, tenantId = {}",
                    archiveContactId, tenantId);
        }
    }

    private WecomExternalCustomerRelation insertRelation(
            WecomOrgBind orgBind, Long externalCustomerId,
            ArchiveCandidateRespVo candidate,
            WecomConstants.ExternalRelationSource source,
            WecomConstants.ExternalRelationPrimaryStatus primaryStatus,
            Long operator, Date now) {
        WecomExternalCustomerRelation relation = buildRelation(orgBind, externalCustomerId,
                candidate, source, primaryStatus, operator, now);
        try {
            relationMapper.insertRelation(relation);
        } catch (DuplicateKeyException duplicate) {
            log.warn("企微外部联系人档案关系并发重复，忽略重复记录，orgBindId = {}, externalCustomerId = {}, archiveType = {}, archiveId = {}, archiveContactId = {}",
                    orgBind.getOrgBindId(), externalCustomerId, relation.getArchiveType(),
                    relation.getArchiveId(), relation.getArchiveContactId());
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_ALREADY_EXISTS, duplicate);
        }
        return relation;
    }

    private WecomExternalCustomerRelation buildRelation(
            WecomOrgBind orgBind, Long externalCustomerId,
            ArchiveCandidateRespVo candidate,
            WecomConstants.ExternalRelationSource source,
            WecomConstants.ExternalRelationPrimaryStatus primaryStatus,
            Long operator, Date now) {
        WecomExternalCustomerRelation relation = new WecomExternalCustomerRelation();
        relation.setRelationId(IdWorker.getId());
        relation.setOrgBindId(orgBind.getOrgBindId());
        relation.setExternalCustomerId(externalCustomerId);
        relation.setArchiveType(WecomConstants.ArchiveType.fromValue(
                candidate.getArchiveType()).getValue());
        relation.setArchiveId(candidate.getArchiveId());
        relation.setArchiveContactId(candidate.getArchiveContactId());
        relation.setMatchedMobile(candidate.getNormalizedMatchedMobile());
        relation.setArchiveCode(candidate.getArchiveCode());
        relation.setArchiveName(candidate.getArchiveName());
        relation.setArchiveContactName(candidate.getArchiveContactName());
        relation.setRelationSource(source.getValue());
        relation.setPrimaryStatus(primaryStatus.getValue());
        relation.setRelationStatus(WecomConstants.ExternalRelationStatus.ACTIVE.getValue());
        relation.setMatchTime(now);
        relation.setMatchBy(operator);
        relation.setDeleteFlag(NormalDeleteEnum.NORMAL.getKey());
        relation.setTenantId(orgBind.getTenantId());
        relation.setCreateBy(operator);
        relation.setCreateTime(now);
        relation.setUpdateBy(operator);
        relation.setUpdateTime(now);
        return relation;
    }

    private WecomExternalCustomerRelation requireRelation(
            WecomOrgBind orgBind, Long externalCustomerId, Long relationId) {
        WecomExternalCustomerRelation relation = relationMapper.selectByIdAndTenant(
                relationId, orgBind.getOrgBindId(), orgBind.getTenantId());
        if (relation == null || !externalCustomerId.equals(relation.getExternalCustomerId())) {
            throw new ServiceException(WecomErrorCode.ARCHIVE_RELATION_NOT_FOUND);
        }
        return relation;
    }

    private List<String> customerMobiles(WecomExternalCustomer customer) {
        return new ArrayList<>(mobileVariants(customer.getMobile1(), customer.getMobile2()));
    }

    private Set<String> mobileVariants(String... mobiles) {
        Set<String> result = new LinkedHashSet<>();
        for (String mobile : mobiles) {
            if (mobile == null || mobile.isBlank()) {
                continue;
            }
            String normalized = mobile.replaceAll("[^0-9]", "");
            if (normalized.isBlank()) {
                continue;
            }
            result.add(normalized);
            if (normalized.startsWith("86") && normalized.length() > 11) {
                result.add(normalized.substring(2));
            } else {
                result.add("86" + normalized);
            }
        }
        return result;
    }

    private boolean hasSameMobile(String mobile, Set<String> expectedVariants) {
        if (expectedVariants.isEmpty()) {
            return false;
        }
        for (String variant : mobileVariants(mobile)) {
            if (expectedVariants.contains(variant)) {
                return true;
            }
        }
        return false;
    }

    private String findMatchedMobile(WecomExternalCustomer customer,
                                     Set<String> expectedVariants) {
        String[] mobiles = {customer.getMobile1(), customer.getMobile2()};
        for (String mobile : mobiles) {
            if (mobile != null && hasSameMobile(mobile, expectedVariants)) {
                return mobile.replaceAll("[^0-9]", "");
            }
        }
        return "";
    }

    private List<ArchiveCandidateRespVo> deduplicate(
            List<ArchiveCandidateRespVo> candidates) {
        Map<String, ArchiveCandidateRespVo> result = new LinkedHashMap<>();
        for (ArchiveCandidateRespVo candidate : candidates) {
            if (candidate.getArchiveId() == null || candidate.getArchiveContactId() == null
                    || candidate.getArchiveType() == null) {
                continue;
            }
            String key = candidate.getArchiveType().toUpperCase() + "|"
                    + candidate.getArchiveId() + "|" + candidate.getArchiveContactId();
            result.putIfAbsent(key, candidate);
        }
        return new ArrayList<>(result.values());
    }

    private boolean isActive(WecomExternalCustomerRelation relation) {
        return WecomConstants.ExternalRelationStatus.ACTIVE.getValue()
                .equals(relation.getRelationStatus());
    }

    private Long currentOperator() {
        Long userId = SecurityUtil.getCurrentUserId();
        return userId == null ? CommonConstants.SYSTEM_BY : userId;
    }

    private ExternalCustomerRelationRespVo toVo(
            WecomExternalCustomerRelation source) {
        ExternalCustomerRelationRespVo result = new ExternalCustomerRelationRespVo();
        result.setRelationId(source.getRelationId());
        result.setExternalCustomerId(source.getExternalCustomerId());
        result.setArchiveType(source.getArchiveType());
        result.setArchiveId(source.getArchiveId());
        result.setArchiveContactId(source.getArchiveContactId());
        result.setArchiveCode(source.getArchiveCode());
        result.setArchiveName(source.getArchiveName());
        result.setArchiveContactName(source.getArchiveContactName());
        result.setMatchedMobile(source.getMatchedMobile());
        result.setRelationSource(source.getRelationSource());
        result.setPrimaryStatus(source.getPrimaryStatus());
        result.setRelationStatus(source.getRelationStatus());
        result.setMatchTime(source.getMatchTime());
        result.setInvalidTime(source.getInvalidTime());
        result.setInvalidReason(source.getInvalidReason());
        return result;
    }

    private String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 7) {
            return mobile;
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }
}
