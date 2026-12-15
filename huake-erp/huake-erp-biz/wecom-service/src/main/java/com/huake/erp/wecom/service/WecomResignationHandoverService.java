package com.huake.erp.wecom.service;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.msg.WecomErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.wecom.client.WecomApiClient;
import com.huake.erp.wecom.constant.WecomConstants;
import com.huake.erp.wecom.dao.WecomCorpAppMapper;
import com.huake.erp.wecom.dao.WecomExternalCustomerMapper;
import com.huake.erp.wecom.dao.WecomExternalCustomerRelationMapper;
import com.huake.erp.wecom.dao.WecomInternalUserBindMapper;
import com.huake.erp.wecom.dao.WecomInternalUserMapper;
import com.huake.erp.wecom.dao.WecomOrgBindMapper;
import com.huake.erp.wecom.dao.WecomResignationHandoverArchiveMapper;
import com.huake.erp.wecom.dao.WecomResignationHandoverDetailMapper;
import com.huake.erp.wecom.dao.WecomResignationHandoverOperationLogMapper;
import com.huake.erp.wecom.dao.WecomResignationHandoverSuccessorMapper;
import com.huake.erp.wecom.dao.WecomResignationHandoverTaskMapper;
import com.huake.erp.wecom.dto.OwnerReplacementAssignment;
import com.huake.erp.wecom.entity.WecomCorpApp;
import com.huake.erp.wecom.entity.WecomExternalCustomer;
import com.huake.erp.wecom.entity.WecomExternalCustomerRelation;
import com.huake.erp.wecom.entity.WecomInternalUser;
import com.huake.erp.wecom.entity.WecomInternalUserBind;
import com.huake.erp.wecom.entity.WecomOrgBind;
import com.huake.erp.wecom.entity.WecomResignationHandoverArchive;
import com.huake.erp.wecom.entity.WecomResignationHandoverDetail;
import com.huake.erp.wecom.entity.WecomResignationHandoverOperationLog;
import com.huake.erp.wecom.entity.WecomResignationHandoverSuccessor;
import com.huake.erp.wecom.entity.WecomResignationHandoverTask;
import com.huake.erp.wecom.security.WecomSecretCipher;
import com.huake.erp.wecom.vo.req.ResignationHandoverCreateReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverOperationLogPageReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverPrecheckReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverRetryItemReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverRetryReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverSuccessorListReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverTaskDetailReqVo;
import com.huake.erp.wecom.vo.req.ResignationHandoverTaskPageReqVo;
import com.huake.erp.wecom.vo.req.ResignationManagedCustomerPageReqVo;
import com.huake.erp.wecom.vo.resp.ResignationHandoverCustomerRespVo;
import com.huake.erp.wecom.vo.resp.ResignationHandoverOperationLogRespVo;
import com.huake.erp.wecom.vo.resp.ResignationHandoverPrecheckRespVo;
import com.huake.erp.wecom.vo.resp.ResignationHandoverTaskRespVo;
import com.huake.erp.wecom.vo.resp.ResignationHandoverUserRespVo;
import com.huake.erp.wecom.vo.resp.ResignationManagedArchiveRespVo;
import com.huake.erp.wecom.vo.resp.ResignationManagedCustomerRespVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 企微离职客户继承管理服务。
 *
 * <p>负责管理员预检、幂等建任务、失败重试和查询。企微分批提交与结果轮询由
 * {@link WecomResignationHandoverWorker} 在事务提交后异步执行。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Slf4j
@Service
public class WecomResignationHandoverService {

    @Resource
    private WecomOrgBindMapper orgBindMapper;
    @Resource
    private WecomCorpAppMapper corpAppMapper;
    @Resource
    private WecomInternalUserMapper internalUserMapper;
    @Resource
    private WecomInternalUserBindMapper internalUserBindMapper;
    @Resource
    private WecomExternalCustomerMapper externalCustomerMapper;
    @Resource
    private WecomExternalCustomerRelationMapper externalCustomerRelationMapper;
    @Resource
    private WecomResignationHandoverTaskMapper taskMapper;
    @Resource
    private WecomResignationHandoverSuccessorMapper successorMapper;
    @Resource
    private WecomResignationHandoverDetailMapper detailMapper;
    @Resource
    private WecomResignationHandoverArchiveMapper handoverArchiveMapper;
    @Resource
    private WecomResignationHandoverOperationLogMapper operationLogMapper;
    @Resource
    private WecomApiClient wecomApiClient;
    @Resource
    private WecomSecretCipher secretCipher;
    @Resource
    private WecomArchiveFacade archiveFacade;
    @Resource
    private MessageSource messageSource;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private WecomResignationHandoverWorker handoverWorker;

    /**
     * 查询当前企微组织中的在职成员，作为离职客户接替人候选。
     *
     * <p>候选来源是企微员工镜像，不要求已匹配ERP用户。双归属客户是否允许选择该员工，
     * 仍由预检根据实时ERP匹配、账号状态和客户库容统一判断。</p>
     */
    public List<ResignationHandoverUserRespVo> listSuccessors(
            ResignationHandoverSuccessorListReqVo req) {
        SimpleUserInfo operator = requireCurrentUser();
        WecomOrgBind orgBind = requireActiveOrgBind(req.getOrgBindId(), operator.getTenantId());
        if (!Objects.equals(orgBind.getOrgId(), operator.getOrgId())) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_FOUND);
        }
        return internalUserMapper.selectActiveSuccessors(
                        orgBind.getCorpAppId(), orgBind.getOrgBindId(), orgBind.getOrgId(),
                        operator.getTenantId(), req.getKeyword())
                .stream()
                .map(row -> {
                    ResignationHandoverUserRespVo result = new ResignationHandoverUserRespVo();
                    result.setInternalUserId(row.getInternalUserId());
                    result.setWecomUserId(row.getWecomUserId());
                    result.setUserName(row.getUserName());
                    result.setSysUserId(row.getSysUserId());
                    result.setAccountId(row.getAccountId());
                    result.setErpUserName(row.getSysUserRealName());
                    return result;
                })
                .toList();
    }

    /**
     * 读取企微待分配客户并校验接替成员、ERP客户归属、单分管人规则和客户库容。
     */
    public ResignationHandoverPrecheckRespVo precheck(ResignationHandoverPrecheckReqVo req) {
        SimpleUserInfo operator = requireCurrentUser();
        WecomOrgBind orgBind = requireActiveOrgBind(req.getOrgBindId(), operator.getTenantId());
        WecomCorpApp app = requireCorpApp(orgBind);
        ResignationHandoverUserRespVo handoverUser = requireHandoverUser(orgBind, req.getHandoverInternalUserId());
        ResignationHandoverUserRespVo takeover = requireTakeoverUser(orgBind, req.getTakeoverInternalUserId());
        if (Objects.equals(handoverUser.getInternalUserId(), takeover.getInternalUserId())) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_TAKEOVER_USER_INVALID);
        }

        List<String> externalUserIds = loadUnassignedExternalUserIds(app, handoverUser.getWecomUserId());
//        List<String> externalUserIds = List.of("wmlSvQYQAAdFioR8ZGaGBCTQYQxFDWoQ");
        if (externalUserIds.isEmpty()) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_CUSTOMER_EMPTY);
        }
        List<WecomExternalCustomer> customers = externalCustomerMapper.selectByExternalUserIds(
                app.getCorpAppId(), externalUserIds, app.getTenantId());
        if (customers.isEmpty()) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_CUSTOMER_EMPTY);
        }
        Set<String> mirroredExternalUserIds = customers.stream()
                .map(WecomExternalCustomer::getExternalUserId)
                .collect(Collectors.toSet());
//        if (mirroredExternalUserIds.size() != externalUserIds.size()) {
//            log.warn("企微待分配离职客户存在未同步镜像，orgBindId = {}, missingCount = {}",
//                    orgBind.getOrgBindId(), externalUserIds.stream()
//                            .filter(item -> !mirroredExternalUserIds.contains(item)).count());
//            throw new ServiceException(WecomErrorCode.RESIGNATION_CUSTOMER_EMPTY);
//        }

        List<Long> externalCustomerIds = customers.stream().map(WecomExternalCustomer::getExternalCustomerId).toList();
        List<WecomExternalCustomerRelation> activeRelations = externalCustomerRelationMapper
                .selectByExternalCustomers(orgBind.getOrgBindId(), externalCustomerIds, orgBind.getTenantId())
                .stream().filter(item -> WecomConstants.ArchiveType.CUSTOMER.getValue().equals(item.getArchiveType())
                        && WecomConstants.ExternalRelationStatus.ACTIVE.getValue().equals(item.getRelationStatus())).toList();
        Map<Long, List<WecomExternalCustomerRelation>> relationByExternal = activeRelations.stream()
                .collect(Collectors.groupingBy(WecomExternalCustomerRelation::getExternalCustomerId,
                        LinkedHashMap::new, Collectors.toList()));
        List<Long> archiveIds = activeRelations.stream().map(WecomExternalCustomerRelation::getArchiveId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, ResignationManagedArchiveRespVo> archiveById = archiveFacade
                .listManagedCustomerArchives(orgBind.getTenantId(), orgBind.getOrgId(), archiveIds,
                        handoverUser.getSysUserId())
                .stream().collect(Collectors.toMap(ResignationManagedArchiveRespVo::getCustomerId,
                        Function.identity(), (first, ignored) -> first, LinkedHashMap::new));
        List<OwnerReplacementAssignment> ownerReplacements = new ArrayList<>();
        List<ResignationHandoverCustomerRespVo> customerResponses = new ArrayList<>();
        int matchedCustomerCount = 0;
        for (WecomExternalCustomer customer : customers) {
            List<ResignationManagedArchiveRespVo> archives = buildArchiveResponses(
                    relationByExternal.getOrDefault(customer.getExternalCustomerId(), List.of()), archiveById);
            log.info("企微离职交接预检客户，orgBindId = {}, handoverInternalUserId = {}, "
                            + "handoverSysUserId = {}, takeoverInternalUserId = {}, takeoverSysUserId = {}, "
                            + "externalCustomerId = {}, externalUserId = {}, externalCustomerName = {}, "
                            + "matchedArchiveCount = {}",
                    orgBind.getOrgBindId(), handoverUser.getInternalUserId(),
                    handoverUser.getSysUserId(), takeover.getInternalUserId(),
                    takeover.getSysUserId(), customer.getExternalCustomerId(),
                    customer.getExternalUserId(), customer.getCustomerName(), archives.size());
            if (!archives.isEmpty() && takeover.getSysUserId() == null) {
                throw new ServiceException(WecomErrorCode.RESIGNATION_TAKEOVER_USER_INVALID);
            }
            ResignationHandoverCustomerRespVo response = new ResignationHandoverCustomerRespVo();
            response.setExternalCustomerId(customer.getExternalCustomerId());
            response.setExternalUserId(customer.getExternalUserId());
            response.setCustomerName(customer.getCustomerName());
            response.setTakeoverInternalUserId(takeover.getInternalUserId());
            response.setTakeoverUserName(takeover.getUserName());
            response.setTakeoverSysUserId(takeover.getSysUserId());
            response.setHandoverMode(archives.isEmpty() ? "WECOM_ONLY" : "ERP_AND_WECOM");
            response.setMatchedCustomers(archives);
            if (!archives.isEmpty()) {
                ResignationManagedArchiveRespVo firstArchive = archives.get(0);
                response.setArchiveId(firstArchive.getCustomerId());
                response.setArchiveContactId(null);
                response.setCustomerRelationId(firstArchive.getRelationIds().isEmpty()
                        ? null : firstArchive.getRelationIds().get(0));
            }
            boolean needErpOwnerReplacement = archives.stream()
                    .anyMatch(archive -> needsErpOwnerReplacement(archive, takeover.getSysUserId()));
            response.setTransferStatus(WecomConstants.ResignationTransferStatus.PENDING.getValue());
            response.setErpOwnerStatus(needErpOwnerReplacement
                    ? WecomConstants.ResignationErpOwnerStatus.PENDING.getValue()
                    : WecomConstants.ResignationErpOwnerStatus.NONE.getValue());
            if (!archives.isEmpty()) {
                matchedCustomerCount++;
            }
            customerResponses.add(response);
            for (ResignationManagedArchiveRespVo archive : archives) {
                boolean takeoverIsOwner = archive.getChargeUserIds() != null
                        && archive.getChargeUserIds().contains(takeover.getSysUserId());
                boolean needOwnerReplacement = needsErpOwnerReplacement(archive, takeover.getSysUserId());
                log.info("企微离职交接预检ERP分管人判断，orgBindId = {}, externalCustomerId = {}, "
                                + "externalCustomerName = {}, relationIds = {}, archiveId = {}, "
                                + "archiveCode = {}, archiveName = {}, currentOwnerIds = {}, "
                                + "currentOwnerNames = {}, departedUserIsOwner = {}, "
                                + "takeoverSysUserId = {}, takeoverSysUserName = {}, "
                                + "takeoverIsOwner = {}, needOwnerReplacement = {}, finalOwnerIds = {}, "
                                + "erpOwnerStatus = {}",
                        orgBind.getOrgBindId(), customer.getExternalCustomerId(),
                        customer.getCustomerName(), archive.getRelationIds(),
                        archive.getCustomerId(), archive.getCustomerCode(),
                        archive.getCustomerName(), archive.getChargeUserIds(),
                        archive.getChargeUserNames(), archive.getDepartedUserIsOwner(),
                        takeover.getSysUserId(), takeover.getErpUserName(),
                        takeoverIsOwner, needOwnerReplacement,
                        finalOwnerIdsAfterReplacement(archive, handoverUser.getSysUserId(),
                                takeover.getSysUserId()),
                        needOwnerReplacement
                                ? WecomConstants.ResignationErpOwnerStatus.PENDING.getValue()
                                : WecomConstants.ResignationErpOwnerStatus.NONE.getValue());
                if (needOwnerReplacement) {
                    OwnerReplacementAssignment replacement = new OwnerReplacementAssignment();
                    replacement.setArchiveId(archive.getCustomerId());
                    replacement.setSourceSysUserId(handoverUser.getSysUserId());
                    replacement.setTakeoverSysUserId(takeover.getSysUserId());
                    ownerReplacements.add(replacement);
                }
            }
        }
        archiveFacade.validateOwnerReplacements(
                orgBind.getTenantId(), orgBind.getOrgId(), ownerReplacements,
                operator.getUserId());
        log.info("企微离职交接预检分管人替换校验通过，orgBindId = {}, handoverInternalUserId = {}, "
                        + "takeoverInternalUserId = {}, replacementArchiveCount = {}, "
                        + "replacementArchiveIds = {}",
                orgBind.getOrgBindId(), handoverUser.getInternalUserId(),
                takeover.getInternalUserId(), ownerReplacements.size(),
                ownerReplacements.stream().map(OwnerReplacementAssignment::getArchiveId).toList());

        ResignationHandoverPrecheckRespVo result = new ResignationHandoverPrecheckRespVo();
        result.setHandoverUser(handoverUser);
        result.setTakeoverUsers(List.of(takeover));
        result.setCustomers(customerResponses);
        result.setTotalCount(customerResponses.size());
        result.setMatchedCustomerCount(matchedCustomerCount);
        result.setUnmatchedCustomerCount(customerResponses.size() - matchedCustomerCount);
        result.setOwnerValidationPassed(true);
        return result;
    }

    /**
     * 查询企微待分配离职客户，并按关联的ERP客户展开分页记录。
     */
    public Page<ResignationManagedCustomerRespVo> pageManagedCustomers(ResignationManagedCustomerPageReqVo req) {
        SimpleUserInfo operator = requireCurrentUser();
        WecomOrgBind orgBind = requireActiveOrgBind(req.getOrgBindId(), operator.getTenantId());
        if (!Objects.equals(orgBind.getOrgId(), operator.getOrgId())) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_FOUND);
        }
        WecomCorpApp app = requireCorpApp(orgBind);
        ResignationHandoverUserRespVo handoverUser = requireHandoverUser(orgBind, req.getHandoverInternalUserId());
        List<String> externalUserIds = loadUnassignedExternalUserIds(app, handoverUser.getWecomUserId());
//        List<String> externalUserIds = List.of("wmlSvQYQAAdFioR8ZGaGBCTQYQxFDWoQ");
        if (externalUserIds.isEmpty()) {
            return new Page<>(req.getPageNum(), req.getPageSize(), 0);
        }
        List<WecomExternalCustomer> customers = externalCustomerMapper.selectByExternalUserIds(
                app.getCorpAppId(), externalUserIds, operator.getTenantId());
        Set<String> mirroredIds = customers.stream().map(WecomExternalCustomer::getExternalUserId)
                .collect(Collectors.toSet());
//        if (mirroredIds.size() != externalUserIds.size()) {
//            log.warn("企微离职客户存在未同步镜像，orgBindId = {}, missingCount = {}",
//                    orgBind.getOrgBindId(), externalUserIds.stream().filter(id -> !mirroredIds.contains(id)).count());
//            throw new ServiceException(WecomErrorCode.RESIGNATION_CUSTOMER_EMPTY);
//        }
        List<Long> externalCustomerIds = customers.stream()
                .map(WecomExternalCustomer::getExternalCustomerId).toList();
        List<WecomExternalCustomerRelation> activeRelations = externalCustomerRelationMapper
                .selectByExternalCustomers(orgBind.getOrgBindId(), externalCustomerIds, operator.getTenantId())
                .stream().filter(item -> WecomConstants.ArchiveType.CUSTOMER.getValue().equals(item.getArchiveType())
                        && WecomConstants.ExternalRelationStatus.ACTIVE.getValue().equals(item.getRelationStatus()))
                .toList();
        Map<Long, List<WecomExternalCustomerRelation>> relationByExternal = activeRelations.stream()
                .collect(Collectors.groupingBy(WecomExternalCustomerRelation::getExternalCustomerId,
                        LinkedHashMap::new, Collectors.toList()));
        List<Long> archiveIds = activeRelations.stream().map(WecomExternalCustomerRelation::getArchiveId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, ResignationManagedArchiveRespVo> archiveById = archiveFacade
                .listManagedCustomerArchives(operator.getTenantId(), orgBind.getOrgId(), archiveIds,
                        handoverUser.getSysUserId())
                .stream().collect(Collectors.toMap(ResignationManagedArchiveRespVo::getCustomerId,
                        Function.identity(), (first, ignored) -> first, LinkedHashMap::new));
        Map<String, WecomExternalCustomer> customerByExternalUserId = customers.stream()
                .collect(Collectors.toMap(WecomExternalCustomer::getExternalUserId,
                        Function.identity(), (first, ignored) -> first, LinkedHashMap::new));
        List<ResignationManagedCustomerRespVo> all = new ArrayList<>();
        for (String externalUserId : externalUserIds) {
            WecomExternalCustomer customer = customerByExternalUserId.get(externalUserId);
            if (customer == null) {
                continue;
            }
            List<ResignationManagedArchiveRespVo> archives = buildArchiveResponses(
                    relationByExternal.getOrDefault(customer.getExternalCustomerId(), List.of()),
                    archiveById);
            boolean externalCustomerMatched = containsKeyword(customer, req.getKeyword());
            if (archives.isEmpty()) {
                if (hasKeyword(req.getKeyword()) && !externalCustomerMatched) {
                    continue;
                }
                all.add(buildManagedCustomerRecord(customer, handoverUser, List.of(), null));
                continue;
            }
            for (ResignationManagedArchiveRespVo archive : archives) {
                if (hasKeyword(req.getKeyword())
                        && !externalCustomerMatched
                        && !containsKeyword(archive, req.getKeyword())) {
                    continue;
                }
                all.add(buildManagedCustomerRecord(customer, handoverUser, archives, archive));
            }
        }
        int from = Math.min((req.getPageNum() - 1) * req.getPageSize(), all.size());
        int to = Math.min(from + req.getPageSize(), all.size());
        Page<ResignationManagedCustomerRespVo> result = new Page<>(req.getPageNum(), req.getPageSize(), all.size());
        result.setRecords(all.subList(from, to));
        return result;
    }

    private ResignationManagedCustomerRespVo buildManagedCustomerRecord(
            WecomExternalCustomer customer,
            ResignationHandoverUserRespVo handoverUser,
            List<ResignationManagedArchiveRespVo> allMatchedArchives,
            ResignationManagedArchiveRespVo archive) {
        ResignationManagedCustomerRespVo record = new ResignationManagedCustomerRespVo();
        record.setExternalCustomerId(customer.getExternalCustomerId());
        record.setExternalUserId(customer.getExternalUserId());
        record.setExternalCustomerName(customer.getCustomerName());
        record.setHandoverMode(archive == null ? "WECOM_ONLY" : "ERP_AND_WECOM");
        record.setMatchedCustomerCount(allMatchedArchives.size());
        record.setMatchedCustomers(archive == null ? List.of() : List.of(archive));
        record.setHandoverSysUserId(handoverUser.getSysUserId());
        record.setHandoverSysUserName(handoverUser.getErpUserName());
        if (archive != null) {
            record.setCustomerId(archive.getCustomerId());
            record.setCustomerCode(archive.getCustomerCode());
            record.setCustomerName(archive.getCustomerName());
            record.setCustomerShortName(archive.getCustomerShortName());
            record.setCustomerStatus(archive.getCustomerStatus());
            record.setChargeUserNames(String.join(",", archive.getChargeUserNames()));
        }
        return record;
    }

    private boolean hasKeyword(String keyword) {
        return keyword != null && !keyword.isBlank();
    }

    private boolean containsKeyword(WecomExternalCustomer customer, String keyword) {
        return contains(customer.getCustomerName(), keyword)
                || contains(customer.getExternalUserId(), keyword)
                || contains(customer.getCorpName(), keyword);
    }

    private boolean containsKeyword(ResignationManagedArchiveRespVo archive, String keyword) {
        return contains(archive.getCustomerCode(), keyword)
                || contains(archive.getCustomerName(), keyword)
                || contains(archive.getCustomerShortName(), keyword);
    }

    private boolean contains(String value, String keyword) {
        return value != null && keyword != null
                && value.toLowerCase().contains(keyword.toLowerCase());
    }

    private List<ResignationManagedArchiveRespVo> buildArchiveResponses(
            List<WecomExternalCustomerRelation> relations,
            Map<Long, ResignationManagedArchiveRespVo> archiveById) {
        Map<Long, ResignationManagedArchiveRespVo> result = new LinkedHashMap<>();
        for (WecomExternalCustomerRelation relation : relations) {
            ResignationManagedArchiveRespVo source = archiveById.get(relation.getArchiveId());
            if (source == null) {
                continue;
            }
            ResignationManagedArchiveRespVo archive = result.computeIfAbsent(
                    source.getCustomerId(), ignored -> {
                        ResignationManagedArchiveRespVo copy = new ResignationManagedArchiveRespVo();
                        copy.setCustomerId(source.getCustomerId());
                        copy.setCustomerCode(source.getCustomerCode());
                        copy.setCustomerName(source.getCustomerName());
                        copy.setCustomerShortName(source.getCustomerShortName());
                        copy.setCustomerStatus(source.getCustomerStatus());
                        copy.setChargeUserIds(new ArrayList<>(source.getChargeUserIds()));
                        copy.setChargeUserNames(new ArrayList<>(source.getChargeUserNames()));
                        copy.setDepartedUserIsOwner(source.getDepartedUserIsOwner());
                        return copy;
                    });
            if (relation.getRelationId() != null
                    && !archive.getRelationIds().contains(relation.getRelationId())) {
                archive.getRelationIds().add(relation.getRelationId());
            }
        }
        return new ArrayList<>(result.values());
    }

    /**
     * 按后端实时查询到的交接内容幂等创建任务，并在事务提交后投递异步执行。
     */
    @Transactional(rollbackFor = Exception.class)
    public ResignationHandoverTaskRespVo createTask(ResignationHandoverCreateReqVo req) {
        SimpleUserInfo operator = requireCurrentUser();
        ResignationHandoverPrecheckReqVo precheckReq = new ResignationHandoverPrecheckReqVo();
        precheckReq.setOrgBindId(req.getOrgBindId());
        precheckReq.setHandoverInternalUserId(req.getHandoverInternalUserId());
        precheckReq.setTakeoverInternalUserId(req.getTakeoverInternalUserId());
        ResignationHandoverPrecheckRespVo precheck = precheck(precheckReq);
        List<ResignationHandoverCustomerRespVo> customers = precheck.getCustomers();
        if (customers.isEmpty() || precheck.getTakeoverUsers().size() != 1) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_CUSTOMER_EMPTY);
        }
        ResignationHandoverUserRespVo takeover = precheck.getTakeoverUsers().get(0);
        String idempotencyKey = buildTaskIdempotencyKey(
                operator.getTenantId(), req, customers);
        WecomResignationHandoverTask existing = taskMapper
                .selectByIdempotencyKey(operator.getTenantId(), idempotencyKey);
        if (existing != null) {
            return getTask(newTaskDetailReq(existing));
        }

        Date now = new Date();
        WecomResignationHandoverTask task = new WecomResignationHandoverTask();
        task.setHandoverTaskId(IdWorker.getId());
        task.setOrgBindId(req.getOrgBindId());
        task.setHandoverInternalUserId(req.getHandoverInternalUserId());
        task.setHandoverSysUserId(precheck.getHandoverUser().getSysUserId());
        task.setHandoverWecomUserId(precheck.getHandoverUser().getWecomUserId());
        task.setHandoverUserName(precheck.getHandoverUser().getUserName());
        task.setTaskStatus(WecomConstants.ResignationTaskStatus.PENDING.getValue());
        task.setTotalCount(customers.size());
        task.setSuccessCount(0);
        task.setFailCount(0);
        task.setPendingCount(customers.size());
        task.setRetryCount(0);
        task.setIdempotencyKey(idempotencyKey);
        prepareInsert(task, operator.getTenantId(), operator.getUserId(), now);
        try {
            taskMapper.insertTask(task);
        } catch (DuplicateKeyException duplicate) {
            WecomResignationHandoverTask duplicated = taskMapper.selectByIdempotencyKey(operator.getTenantId(), idempotencyKey);
            if (duplicated == null) {
                throw duplicate;
            }
            return getTask(newTaskDetailReq(duplicated));
        }

        List<WecomResignationHandoverSuccessor> successors = new ArrayList<>();
        for (ResignationHandoverUserRespVo user : precheck.getTakeoverUsers()) {
            WecomResignationHandoverSuccessor successor = new WecomResignationHandoverSuccessor();
            successor.setSuccessorId(IdWorker.getId());
            successor.setHandoverTaskId(task.getHandoverTaskId());
            successor.setTakeoverInternalUserId(user.getInternalUserId());
            successor.setTakeoverWecomUserId(user.getWecomUserId());
            successor.setTakeoverSysUserId(user.getSysUserId());
            successor.setTakeoverUserName(user.getUserName());
            prepareInsert(successor, operator.getTenantId(), operator.getUserId(), now);
            successors.add(successor);
        }
        if (!successors.isEmpty()) {
            successorMapper.insertSuccessorBatch(successors);
        }

        List<WecomResignationHandoverDetail> details = new ArrayList<>();
        List<WecomResignationHandoverArchive> archives = new ArrayList<>();
        for (ResignationHandoverCustomerRespVo customer : customers) {
            WecomResignationHandoverDetail detail = new WecomResignationHandoverDetail();
            detail.setHandoverDetailId(IdWorker.getId());
            detail.setHandoverTaskId(task.getHandoverTaskId());
            detail.setExternalCustomerId(customer.getExternalCustomerId());
            detail.setExternalUserId(customer.getExternalUserId());
            detail.setExternalCustomerName(customer.getCustomerName());
            detail.setCustomerRelationId(customer.getCustomerRelationId());
            detail.setArchiveId(customer.getArchiveId());
            detail.setArchiveContactId(customer.getArchiveContactId());
            detail.setTakeoverInternalUserId(takeover.getInternalUserId());
            detail.setTakeoverWecomUserId(takeover.getWecomUserId());
            detail.setTakeoverSysUserId(takeover.getSysUserId());
            detail.setTransferStatus(WecomConstants.ResignationTransferStatus.PENDING.getValue());
            boolean needErpOwnerReplacement = customer.getMatchedCustomers() != null
                    && customer.getMatchedCustomers().stream()
                    .anyMatch(archive -> needsErpOwnerReplacement(archive, takeover.getSysUserId()));
            detail.setErpOwnerStatus(needErpOwnerReplacement
                    ? WecomConstants.ResignationErpOwnerStatus.PENDING.getValue()
                    : WecomConstants.ResignationErpOwnerStatus.NONE.getValue());
            detail.setRetryCount(0);
            prepareInsert(detail, operator.getTenantId(),
                    operator.getUserId(), now);
            details.add(detail);
            if (customer.getMatchedCustomers() != null) {
                for (ResignationManagedArchiveRespVo archive : customer.getMatchedCustomers()) {
                    WecomResignationHandoverArchive archiveItem = new WecomResignationHandoverArchive();
                    archiveItem.setHandoverArchiveId(IdWorker.getId());
                    archiveItem.setHandoverDetailId(detail.getHandoverDetailId());
                    archiveItem.setRelationId(archive.getRelationIds().isEmpty()
                            ? null : archive.getRelationIds().get(0));
                    archiveItem.setArchiveId(archive.getCustomerId());
                    archiveItem.setArchiveCode(archive.getCustomerCode());
                    archiveItem.setArchiveName(archive.getCustomerName());
                    archiveItem.setSourceOwnerPresent(Boolean.TRUE.equals(archive.getDepartedUserIsOwner()));
                    archiveItem.setErpOwnerStatus(needsErpOwnerReplacement(archive, takeover.getSysUserId())
                            ? WecomConstants.ResignationErpOwnerStatus.PENDING.getValue()
                            : WecomConstants.ResignationErpOwnerStatus.NONE.getValue());
                    prepareInsert(archiveItem, operator.getTenantId(), operator.getUserId(), now);
                    archives.add(archiveItem);
                }
            }
        }
        if (!details.isEmpty()) {
            detailMapper.insertDetailBatch(details);
        }
        if (!archives.isEmpty()) {
            handoverArchiveMapper.insertArchiveBatch(archives);
        }

        insertOperationLog(task,
                WecomConstants.ResignationOperationType.CREATED,
                WecomConstants.ResignationOperatorType.ERP_USER,
                operator.getUserId(), operator.getRealName(),
                null, task.getTaskStatus(), "创建离职客户继承任务", now);
        submitAfterCommit(task.getHandoverTaskId(), task.getTenantId());
        log.info("企微离职客户继承任务创建完成，handoverTaskId = {}, orgBindId = {}, totalCount = {}, operatorId = {}",
                task.getHandoverTaskId(), task.getOrgBindId(),
                task.getTotalCount(), operator.getUserId());
        return getTask(newTaskDetailReq(task));
    }

    private boolean needsErpOwnerReplacement(ResignationManagedArchiveRespVo archive, Long takeoverSysUserId) {
        return Boolean.TRUE.equals(archive.getDepartedUserIsOwner())
                && takeoverSysUserId != null;
    }

    private List<Long> finalOwnerIdsAfterReplacement(ResignationManagedArchiveRespVo archive,
                                                     Long departedSysUserId, Long takeoverSysUserId) {
        if (!Boolean.TRUE.equals(archive.getDepartedUserIsOwner())) {
            return archive.getChargeUserIds();
        }
        LinkedHashSet<Long> finalOwnerIds = archive.getChargeUserIds() == null
                ? new LinkedHashSet<>() : new LinkedHashSet<>(archive.getChargeUserIds());
        finalOwnerIds.remove(departedSysUserId);
        if (takeoverSysUserId != null) {
            finalOwnerIds.add(takeoverSysUserId);
        }
        return new ArrayList<>(finalOwnerIds);
    }

    /**
     * 使用组织、离职员工、接替员工和全部待交接企微客户生成稳定的任务摘要。
     */
    private String buildTaskIdempotencyKey(
            Long tenantId, ResignationHandoverCreateReqVo req,
            List<ResignationHandoverCustomerRespVo> customers) {
        String assignments = customers.stream()
                .map(customer -> customer.getExternalUserId() + "->"
                        + customer.getTakeoverInternalUserId())
                .sorted()
                .collect(Collectors.joining(","));
        return sha256(tenantId + ":" + req.getOrgBindId() + ":"
                + req.getHandoverInternalUserId() + ":"
                + req.getTakeoverInternalUserId() + ":" + assignments);
    }

    /**
     * 分页查询组织下的离职继承任务。
     */
    public Page<ResignationHandoverTaskRespVo> pageTasks(
            ResignationHandoverTaskPageReqVo req) {
        SimpleUserInfo operator = requireCurrentUser();
        requireOrgBind(req.getOrgBindId(), operator.getTenantId());
        Page<WecomResignationHandoverTask> page = taskMapper.selectPageByOrgBind(
                new Page<>(req.getPageNum(), req.getPageSize()),
                req.getOrgBindId(), operator.getTenantId());
        Page<ResignationHandoverTaskRespVo> result =
                new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream()
                .map(this::toTaskSummary).toList());
        return result;
    }

    /**
     * 查询离职继承任务、接替人快照和客户明细。
     */
    public ResignationHandoverTaskRespVo getTask(
            ResignationHandoverTaskDetailReqVo req) {
        SimpleUserInfo operator = requireCurrentUser();
        requireOrgBind(req.getOrgBindId(), operator.getTenantId());
        WecomResignationHandoverTask task = taskMapper.selectByIdAndTenant(
                req.getHandoverTaskId(), req.getOrgBindId(),
                operator.getTenantId());
        if (task == null) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_TASK_NOT_FOUND);
        }
        ResignationHandoverTaskRespVo result = toTaskSummary(task);
        List<WecomResignationHandoverSuccessor> successors = successorMapper.selectByTask(task.getHandoverTaskId(), task.getTenantId());
        Map<Long, String> takeoverNames = successors.stream()
                .collect(Collectors.toMap(
                        WecomResignationHandoverSuccessor::getTakeoverInternalUserId,
                        WecomResignationHandoverSuccessor::getTakeoverUserName,
                        (first, ignored) -> first));
        result.setTakeoverUsers(successors.stream()
                .map(this::toUserResponse).toList());
        List<WecomResignationHandoverDetail> details = detailMapper.selectByTask(
                task.getHandoverTaskId(), task.getTenantId());
        Map<Long, List<WecomResignationHandoverArchive>> archivesByDetail =
                handoverArchiveMapper.selectByTask(task.getHandoverTaskId(), task.getTenantId())
                        .stream().collect(Collectors.groupingBy(
                                WecomResignationHandoverArchive::getHandoverDetailId,
                                LinkedHashMap::new, Collectors.toList()));
        result.setDetails(details.stream().map(item -> toCustomerResponse(
                        item, takeoverNames.get(item.getTakeoverInternalUserId()),
                        archivesByDetail.getOrDefault(item.getHandoverDetailId(), List.of())))
                .toList());
        return result;
    }

    /**
     * 将失败明细或ERP分管人待处理明细重新置为可执行状态。
     */
    @Transactional(rollbackFor = Exception.class)
    public ResignationHandoverTaskRespVo retry(
            ResignationHandoverRetryReqVo req) {
        SimpleUserInfo operator = requireCurrentUser();
        WecomOrgBind orgBind = requireActiveOrgBind(req.getOrgBindId(), operator.getTenantId());
        WecomResignationHandoverTask task = taskMapper.selectByIdAndTenant(
                req.getHandoverTaskId(), req.getOrgBindId(),
                operator.getTenantId());
        if (task == null) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_TASK_NOT_FOUND);
        }
        if (!WecomConstants.ResignationTaskStatus.PARTIAL.getValue()
                .equals(task.getTaskStatus())
                && !WecomConstants.ResignationTaskStatus.FAILED.getValue()
                .equals(task.getTaskStatus())
                && !WecomConstants.ResignationTaskStatus.SUCCESS.getValue()
                .equals(task.getTaskStatus())) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_TASK_STATUS_INVALID);
        }
        List<WecomResignationHandoverDetail> retryable = detailMapper.selectRetryableByTask(task.getHandoverTaskId(), task.getTenantId());
        if (retryable.isEmpty()) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_TASK_STATUS_INVALID);
        }
        Map<Long, ResignationHandoverRetryItemReqVo> requested =
                req.getItems() == null || req.getItems().isEmpty()
                        ? Map.of()
                        : req.getItems().stream().collect(Collectors.toMap(
                        ResignationHandoverRetryItemReqVo::getHandoverDetailId,
                        Function.identity(),
                        (first, ignored) -> first,
                        LinkedHashMap::new));
        List<WecomResignationHandoverDetail> selected = requested.isEmpty()
                ? retryable
                : retryable.stream()
                .filter(item -> requested.containsKey(
                        item.getHandoverDetailId()))
                .toList();
        if (selected.isEmpty() || (!requested.isEmpty()
                && selected.size() != requested.size())) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_TASK_STATUS_INVALID);
        }

        Date now = new Date();
        for (WecomResignationHandoverDetail detail : selected) {
            ResignationHandoverRetryItemReqVo retryItem =
                    requested.get(detail.getHandoverDetailId());
            Long newTakeoverInternalUserId = retryItem == null ? null : retryItem.getTakeoverInternalUserId();
            if (newTakeoverInternalUserId != null
                    && !newTakeoverInternalUserId.equals(
                    detail.getTakeoverInternalUserId())) {
                if (WecomConstants.ResignationTransferStatus.SUCCESS.getValue()
                        .equals(detail.getTransferStatus())) {
                    throw new ServiceException(WecomErrorCode.RESIGNATION_TASK_STATUS_INVALID);
                }
                ResignationHandoverUserRespVo takeover =
                        requireTakeoverUser(
                                orgBind, newTakeoverInternalUserId);
                detail.setTakeoverInternalUserId(
                        takeover.getInternalUserId());
                detail.setTakeoverWecomUserId(takeover.getWecomUserId());
                detail.setTakeoverSysUserId(takeover.getSysUserId());
            }
            if (!WecomConstants.ResignationTransferStatus.SUCCESS.getValue()
                    .equals(detail.getTransferStatus())) {
                detail.setTransferStatus(
                        WecomConstants.ResignationTransferStatus.PENDING
                                .getValue());
            }
            detail.setErpOwnerStatus(WecomConstants.ResignationErpOwnerStatus.PENDING.getValue());
            detail.setRetryCount(valueOrZero(detail.getRetryCount()) + 1);
            detail.setNextRetryTime(null);
            detail.setErrorCode(null);
            detail.setErrorMessage(null);
            detail.setUpdateBy(operator.getUserId());
            detail.setUpdateTime(now);
            detailMapper.updateDetail(detail);
            handoverArchiveMapper.resetOwnerStatusForRetry(
                    detail.getHandoverDetailId(), task.getTenantId(),
                    WecomConstants.ResignationErpOwnerStatus.PENDING.getValue(),
                    operator.getUserId(), now);
        }

        Integer beforeStatus = task.getTaskStatus();
        List<WecomResignationHandoverDetail> allDetails = detailMapper.selectByTask(task.getHandoverTaskId(), task.getTenantId());
        task.setTaskStatus(WecomConstants.ResignationTaskStatus.PENDING.getValue());
        task.setSuccessCount(countTransferStatus(allDetails, WecomConstants.ResignationTransferStatus.SUCCESS));
        task.setFailCount(countTransferFailures(allDetails));
        task.setPendingCount(countTransferPending(allDetails));
        task.setRetryCount(valueOrZero(task.getRetryCount()) + 1);
        task.setFinishTime(null);
        task.setLastErrorCode(null);
        task.setLastErrorMessage(null);
        task.setUpdateBy(operator.getUserId());
        task.setUpdateTime(now);
        taskMapper.updateTask(task);
        insertOperationLog(task,
                WecomConstants.ResignationOperationType.RETRIED,
                WecomConstants.ResignationOperatorType.ERP_USER,
                operator.getUserId(), operator.getRealName(),
                beforeStatus, task.getTaskStatus(),
                "重试离职客户继承失败明细", now);
        submitAfterCommit(task.getHandoverTaskId(), task.getTenantId());
        return getTask(newTaskDetailReq(task));
    }

    /**
     * 分页查询不可变操作日志。
     */
    public Page<ResignationHandoverOperationLogRespVo> pageOperationLogs(
            ResignationHandoverOperationLogPageReqVo req) {
        SimpleUserInfo operator = requireCurrentUser();
        requireOrgBind(req.getOrgBindId(), operator.getTenantId());
        String keyword = req.getKeyword() == null ? null : req.getKeyword().trim();
        req.setKeyword(keyword == null || keyword.isEmpty() ? null : keyword);
        String systemOperatorName = message("wecom.resignation.operator.system");
        boolean systemOperatorMatched = req.getKeyword() != null
                && systemOperatorName.toLowerCase(UserLocaleContextHolder.getLocale())
                .contains(req.getKeyword().toLowerCase(UserLocaleContextHolder.getLocale()));
        Page<WecomResignationHandoverOperationLog> page =
                operationLogMapper.selectPageByOrgBind(
                        new Page<>(req.getPageNum(), req.getPageSize()),
                        req, operator.getTenantId(), systemOperatorMatched);
        Page<ResignationHandoverOperationLogRespVo> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        result.setRecords(page.getRecords().stream().map(this::toOperationLogResponse).toList());
        return result;
    }

    /**
     * 获取待分配的离职成员客户
     *
     * @param app
     * @param handoverWecomUserId
     * @return
     */
    private List<String> loadUnassignedExternalUserIds(WecomCorpApp app, String handoverWecomUserId) {
        String accessToken = wecomApiClient.getAccessToken(app.getCorpId(), secretCipher.decrypt(app.getSecretCiphertext()));
        Set<String> result = new LinkedHashSet<>();
        Set<String> cursors = new LinkedHashSet<>();
        String cursor = null;
        while (true) {
            Map<String, Object> response = wecomApiClient.getUnassignedExternalContacts(accessToken, cursor);
            for (Map<String, Object> item : wecomApiClient.list(response, "info")) {
                String sourceUserId = wecomApiClient.asString(item.get("handover_userid"));
                String externalUserId = wecomApiClient.asString(item.get("external_userid"));
                if (handoverWecomUserId.equals(sourceUserId)
                        && externalUserId != null
                        && !externalUserId.isBlank()) {
                    result.add(externalUserId);
                }
            }
            String nextCursor = wecomApiClient.asString(response.get("next_cursor"));
            if (isLastPage(response.get("is_last")) || nextCursor == null || nextCursor.isBlank()) {
                break;
            }
            if (!cursors.add(nextCursor)) {
                throw new ServiceException(WecomErrorCode.API_RESPONSE_INVALID);
            }
            cursor = nextCursor;
        }
        return new ArrayList<>(result);
    }

    private boolean isLastPage(Object value) {
        return Boolean.TRUE.equals(value)
                || "true".equalsIgnoreCase(String.valueOf(value))
                || "1".equals(String.valueOf(value));
    }

    private ResignationHandoverUserRespVo requireHandoverUser(WecomOrgBind orgBind, Long internalUserId) {
        ResignationHandoverUserRespVo user = requireMatchedUser(orgBind, internalUserId, false);
        WecomInternalUser internalUser = internalUserMapper.selectByIdAndTenant(internalUserId, orgBind.getCorpAppId(), orgBind.getTenantId());
        if (internalUser == null || !Integer.valueOf(0).equals(internalUser.getIsActive())) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_SOURCE_USER_INVALID);
        }
        return user;
    }

    private ResignationHandoverUserRespVo requireTakeoverUser(WecomOrgBind orgBind, Long internalUserId) {
        WecomInternalUser internalUser = internalUserMapper.selectByIdAndTenant(internalUserId, orgBind.getCorpAppId(), orgBind.getTenantId());
        if (internalUser == null || !Integer.valueOf(1).equals(internalUser.getIsActive())) {
            throw new ServiceException(WecomErrorCode.RESIGNATION_TAKEOVER_USER_INVALID);
        }
        ResignationHandoverUserRespVo result = new ResignationHandoverUserRespVo();
        result.setInternalUserId(internalUser.getInternalUserId());
        result.setWecomUserId(internalUser.getWecomUserId());
        result.setUserName(internalUser.getUserName());
        WecomInternalUserBind bind = internalUserBindMapper.selectByOrgAndInternalUser(
                orgBind.getOrgBindId(), internalUserId, orgBind.getTenantId());
        if (bind == null || !WecomConstants.InternalUserMatchStatus.MATCHED.getValue().equals(bind.getMatchStatus()) || bind.getSysUserId() == null) {
            return result;
        }
        SysUser erpUser = sysUserService.getById(bind.getSysUserId());
        if (erpUser == null || !orgBind.getOrgId().equals(erpUser.getOrgId())
                || !orgBind.getTenantId().equals(erpUser.getTenantId())
                || (erpUser.getUserStatus() != null && erpUser.getUserStatus() != 0)
//                || Boolean.FALSE.equals(erpUser.getJobStatus())
        ) {
            return result;
        }
        result.setSysUserId(bind.getSysUserId());
        result.setAccountId(bind.getAccountId());
        result.setErpUserName(erpUser.getRealName());
        return result;
    }

    private ResignationHandoverUserRespVo requireMatchedUser(
            WecomOrgBind orgBind, Long internalUserId,
            boolean requireActive) {
        WecomInternalUser internalUser = internalUserMapper.selectByIdAndTenant(internalUserId, orgBind.getCorpAppId(),
                orgBind.getTenantId());
        WecomInternalUserBind bind = internalUserBindMapper.selectByOrgAndInternalUser(
                orgBind.getOrgBindId(), internalUserId,
                orgBind.getTenantId());
        if (internalUser == null || bind == null
                || !WecomConstants.InternalUserMatchStatus.MATCHED.getValue()
                .equals(bind.getMatchStatus())
                || bind.getSysUserId() == null
                || (requireActive && !Integer.valueOf(1)
                .equals(internalUser.getIsActive()))) {
            throw new ServiceException(requireActive
                    ? WecomErrorCode.RESIGNATION_TAKEOVER_USER_INVALID
                    : WecomErrorCode.RESIGNATION_SOURCE_USER_INVALID);
        }
        SysUser erpUser = sysUserService.getById(bind.getSysUserId());
        if (erpUser == null
                || !orgBind.getOrgId().equals(erpUser.getOrgId())
                || !orgBind.getTenantId().equals(erpUser.getTenantId())
                || (requireActive && ((erpUser.getUserStatus() != null && erpUser.getUserStatus() != 0)
//                || Boolean.FALSE.equals(erpUser.getJobStatus())
        ))) {
            throw new ServiceException(requireActive
                    ? WecomErrorCode.RESIGNATION_TAKEOVER_USER_INVALID
                    : WecomErrorCode.RESIGNATION_SOURCE_USER_INVALID);
        }
        ResignationHandoverUserRespVo result = new ResignationHandoverUserRespVo();
        result.setInternalUserId(internalUser.getInternalUserId());
        result.setWecomUserId(internalUser.getWecomUserId());
        result.setUserName(internalUser.getUserName());
        result.setSysUserId(bind.getSysUserId());
        result.setAccountId(bind.getAccountId());
        result.setErpUserName(erpUser.getRealName());
        return result;
    }

    private ResignationHandoverCustomerRespVo toPrecheckCustomer(
            WecomExternalCustomer customer,
            WecomExternalCustomerRelation relation,
            ResignationHandoverUserRespVo takeover) {
        ResignationHandoverCustomerRespVo result = new ResignationHandoverCustomerRespVo();
        result.setExternalCustomerId(customer.getExternalCustomerId());
        result.setExternalUserId(customer.getExternalUserId());
        result.setCustomerName(customer.getCustomerName());
        if (relation != null) {
            result.setCustomerRelationId(relation.getRelationId());
            result.setArchiveId(relation.getArchiveId());
            result.setArchiveContactId(relation.getArchiveContactId());
        }
        if (takeover != null) {
            result.setTakeoverInternalUserId(takeover.getInternalUserId());
            result.setTakeoverUserName(takeover.getUserName());
            result.setTakeoverSysUserId(takeover.getSysUserId());
        }
        result.setTransferStatus(WecomConstants.ResignationTransferStatus.PENDING.getValue());
        result.setErpOwnerStatus(WecomConstants.ResignationErpOwnerStatus.PENDING.getValue());
        result.setRetryCount(0);
        return result;
    }

    private ResignationHandoverTaskRespVo toTaskSummary(
            WecomResignationHandoverTask task) {
        ResignationHandoverTaskRespVo result = new ResignationHandoverTaskRespVo();
        result.setHandoverTaskId(task.getHandoverTaskId());
        result.setOrgBindId(task.getOrgBindId());
        result.setHandoverInternalUserId(task.getHandoverInternalUserId());
        result.setHandoverUserName(task.getHandoverUserName());
        result.setTaskStatus(task.getTaskStatus());
        result.setTotalCount(task.getTotalCount());
        result.setSuccessCount(task.getSuccessCount());
        result.setFailCount(task.getFailCount());
        result.setPendingCount(task.getPendingCount());
        result.setRetryCount(task.getRetryCount());
        result.setLastErrorCode(task.getLastErrorCode());
        result.setLastErrorMessage(task.getLastErrorMessage());
        result.setStartTime(task.getStartTime());
        result.setFinishTime(task.getFinishTime());
        result.setCreateTime(task.getCreateTime());
        return result;
    }

    private ResignationHandoverUserRespVo toUserResponse(
            WecomResignationHandoverSuccessor source) {
        ResignationHandoverUserRespVo result = new ResignationHandoverUserRespVo();
        result.setInternalUserId(source.getTakeoverInternalUserId());
        result.setWecomUserId(source.getTakeoverWecomUserId());
        result.setUserName(source.getTakeoverUserName());
        result.setSysUserId(source.getTakeoverSysUserId());
        return result;
    }

    private ResignationHandoverCustomerRespVo toCustomerResponse(
            WecomResignationHandoverDetail source,
            String takeoverUserName,
            List<WecomResignationHandoverArchive> archives) {
        ResignationHandoverCustomerRespVo result = new ResignationHandoverCustomerRespVo();
        result.setHandoverDetailId(source.getHandoverDetailId());
        result.setExternalCustomerId(source.getExternalCustomerId());
        result.setExternalUserId(source.getExternalUserId());
        result.setCustomerName(source.getExternalCustomerName());
        result.setHandoverMode(archives.isEmpty() ? "WECOM_ONLY" : "ERP_AND_WECOM");
        result.setMatchedCustomers(archives.stream().map(this::toManagedArchiveResponse).toList());
        result.setCustomerRelationId(source.getCustomerRelationId());
        result.setArchiveId(source.getArchiveId());
        result.setArchiveContactId(source.getArchiveContactId());
        result.setTakeoverInternalUserId(source.getTakeoverInternalUserId());
        result.setTakeoverUserName(takeoverUserName);
        result.setTakeoverSysUserId(source.getTakeoverSysUserId());
        result.setTransferStatus(source.getTransferStatus());
        result.setErpOwnerStatus(source.getErpOwnerStatus());
        result.setRetryCount(source.getRetryCount());
        result.setTransferTime(source.getTransferTime());
        result.setErrorCode(source.getErrorCode());
        result.setErrorMessage(source.getErrorMessage());
        return result;
    }

    private ResignationManagedArchiveRespVo toManagedArchiveResponse(
            WecomResignationHandoverArchive source) {
        ResignationManagedArchiveRespVo result = new ResignationManagedArchiveRespVo();
        result.setCustomerId(source.getArchiveId());
        result.setCustomerCode(source.getArchiveCode());
        result.setCustomerName(source.getArchiveName());
        result.setRelationIds(source.getRelationId() == null
                ? new ArrayList<>() : new ArrayList<>(List.of(source.getRelationId())));
        result.setDepartedUserIsOwner(source.getSourceOwnerPresent());
        result.setErpOwnerStatus(source.getErpOwnerStatus());
        return result;
    }

    private ResignationHandoverOperationLogRespVo toOperationLogResponse(
            WecomResignationHandoverOperationLog source) {
        ResignationHandoverOperationLogRespVo result = new ResignationHandoverOperationLogRespVo();
        result.setOperationLogId(source.getOperationLogId());
        result.setHandoverTaskId(source.getHandoverTaskId());
        result.setOperationType(source.getOperationType());
        result.setOperatorType(source.getOperatorType());
        boolean systemOperator = CommonConstants.SYSTEM_BY.equals(source.getOperatorUserId())
                || WecomConstants.ResignationOperatorType.SYSTEM.getValue()
                .equals(source.getOperatorType());
        result.setOperatorUserName(systemOperator
                ? message("wecom.resignation.operator.system")
                : source.getOperatorUserName());
        result.setHandoverUserName(source.getHandoverUserName());
        result.setTakeoverUserSummary(source.getTakeoverUserSummary());
        result.setBeforeStatus(source.getBeforeStatus());
        result.setAfterStatus(source.getAfterStatus());
        result.setTotalCount(source.getTotalCount());
        result.setSuccessCount(source.getSuccessCount());
        result.setFailCount(source.getFailCount());
        result.setPendingCount(source.getPendingCount());
        result.setOperationMessage(source.getOperationMessage());
        result.setOperationTime(source.getOperationTime());
        return result;
    }

    private String message(String key, Object... args) {
        return messageSource.getMessage(
                key, args, UserLocaleContextHolder.getLocale());
    }

    private void insertOperationLog(
            WecomResignationHandoverTask task,
            WecomConstants.ResignationOperationType operationType,
            WecomConstants.ResignationOperatorType operatorType,
            Long operatorUserId, String operatorUserName,
            Integer beforeStatus, Integer afterStatus,
            String operationMessage, Date operationTime) {
        List<WecomResignationHandoverSuccessor> successors = successorMapper.selectByTask(task.getHandoverTaskId(), task.getTenantId());
        WecomResignationHandoverOperationLog operationLog = new WecomResignationHandoverOperationLog();
        operationLog.setOperationLogId(IdWorker.getId());
        operationLog.setHandoverTaskId(task.getHandoverTaskId());
        operationLog.setOrgBindId(task.getOrgBindId());
        operationLog.setOperationType(operationType.getValue());
        operationLog.setOperatorType(operatorType.getValue());
        operationLog.setOperatorUserId(operatorUserId);
        operationLog.setOperatorUserName(operatorUserName == null || operatorUserName.isBlank() ? "系统" : operatorUserName);
        operationLog.setHandoverInternalUserId(task.getHandoverInternalUserId());
        operationLog.setHandoverUserName(task.getHandoverUserName());
        operationLog.setTakeoverUserSummary(successors.stream()
                .map(WecomResignationHandoverSuccessor::getTakeoverUserName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(",")));
        operationLog.setBeforeStatus(beforeStatus);
        operationLog.setAfterStatus(afterStatus);
        operationLog.setTotalCount(task.getTotalCount());
        operationLog.setSuccessCount(task.getSuccessCount());
        operationLog.setFailCount(task.getFailCount());
        operationLog.setPendingCount(task.getPendingCount());
        operationLog.setOperationMessage(operationMessage);
        operationLog.setOperationTime(operationTime);
        prepareInsert(operationLog, task.getTenantId(), operatorUserId == null ? CommonConstants.SYSTEM_BY : operatorUserId, operationTime);
        operationLogMapper.insertOperationLog(operationLog);
    }

    private WecomOrgBind requireActiveOrgBind(
            Long orgBindId, Long tenantId) {
        WecomOrgBind orgBind = requireOrgBind(orgBindId, tenantId);
        if (!WecomConstants.OrgBindStatus.ACTIVE.getValue().equals(orgBind.getBindStatus())) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_ACTIVE);
        }
        return orgBind;
    }

    private WecomOrgBind requireOrgBind(Long orgBindId, Long tenantId) {
        WecomOrgBind orgBind =
                orgBindMapper.selectByIdAndTenant(orgBindId, tenantId);
        if (orgBind == null) {
            throw new ServiceException(WecomErrorCode.ORG_BIND_NOT_FOUND);
        }
        return orgBind;
    }

    private WecomCorpApp requireCorpApp(WecomOrgBind orgBind) {
        WecomCorpApp app = corpAppMapper.selectByIdAndTenant(
                orgBind.getCorpAppId(), orgBind.getTenantId());
        if (app == null) {
            throw new ServiceException(WecomErrorCode.CORP_APP_NOT_FOUND);
        }
        return app;
    }

    private SimpleUserInfo requireCurrentUser() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        if (user == null || user.getUserId() == null
                || user.getTenantId() == null) {
            throw new ServiceException(WecomErrorCode.CURRENT_TENANT_NOT_FOUND);
        }
        return user;
    }

    private ResignationHandoverTaskDetailReqVo newTaskDetailReq(
            WecomResignationHandoverTask task) {
        ResignationHandoverTaskDetailReqVo req =
                new ResignationHandoverTaskDetailReqVo();
        req.setOrgBindId(task.getOrgBindId());
        req.setHandoverTaskId(task.getHandoverTaskId());
        return req;
    }

    private void prepareInsert(
            BaseModel model,
            Long tenantId, Long operatorId, Date now) {
        model.setDeleteFlag(CommonConstants.ZERO);
        model.setTenantId(tenantId);
        model.setCreateBy(operatorId);
        model.setCreateTime(now);
        model.setUpdateBy(operatorId);
        model.setUpdateTime(now);
    }

    private void submitAfterCommit(Long handoverTaskId, Long tenantId) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            handoverWorker.submit(handoverTaskId, tenantId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        handoverWorker.submit(handoverTaskId, tenantId);
                    }
                });
    }

    private int countTransferStatus(
            List<WecomResignationHandoverDetail> details,
            WecomConstants.ResignationTransferStatus status) {
        return (int) details.stream()
                .filter(item -> status.getValue()
                        .equals(item.getTransferStatus()))
                .count();
    }

    private int countTransferFailures(
            List<WecomResignationHandoverDetail> details) {
        return (int) details.stream()
                .filter(item -> WecomConstants.ResignationTransferStatus.REJECTED
                        .getValue().equals(item.getTransferStatus())
                        || WecomConstants.ResignationTransferStatus.CUSTOMER_LIMIT
                        .getValue().equals(item.getTransferStatus())
                        || WecomConstants.ResignationTransferStatus.API_FAILED
                        .getValue().equals(item.getTransferStatus()))
                .count();
    }

    private int countTransferPending(
            List<WecomResignationHandoverDetail> details) {
        return (int) details.stream()
                .filter(item -> WecomConstants.ResignationTransferStatus.PENDING
                        .getValue().equals(item.getTransferStatus())
                        || WecomConstants.ResignationTransferStatus.SUBMITTED
                        .getValue().equals(item.getTransferStatus())
                        || WecomConstants.ResignationTransferStatus.WAITING
                        .getValue().equals(item.getTransferStatus()))
                .count();
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(hash.length * 2);
            for (byte item : hash) {
                result.append(String.format("%02x", item));
            }
            return result.toString();
        } catch (Exception exception) {
            throw new ServiceException(WecomErrorCode.DATA_PROCESSING_FAILED, exception);
        }
    }
}
