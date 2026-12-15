package com.huake.erp.system.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.ContractTypeEnum;
import com.huake.erp.model.base.enums.DataScopeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.NormalDeleteEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.FileErrorCode;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysContract;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.model.system.enums.ContractBusinessCategoryEnum;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.req.SysContractByBillReqVo;
import com.huake.erp.model.system.vo.req.SysContractPageReqVo;
import com.huake.erp.model.system.vo.req.SysContractReqVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.system.vo.resp.ContractCategoryRespVo;
import com.huake.erp.model.system.vo.resp.ContractDetailRespVo;
import com.huake.erp.model.system.vo.resp.ContractRespVo;
import com.huake.erp.model.system.vo.resp.ContractSourceBillVo;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.SysContractMapper;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 合同管理：来源生成、多附件、归档与回收站。
 *
 * @author sunxk
 * @since 2026-10-28
 */
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.CONTRACT_ADMINISTRATIVE, FileObjTypeEnum.CONTRACT_BUSINESS, FileObjTypeEnum.CONTRACT_COMMERCIAL})
public class SysContractService extends ServiceImpl<SysContractMapper, SysContract> implements IFileObjService {
    /**
     * 仅用于合同：从回收站移除后不可恢复，保留记录以阻止订单再次自动生成。
     */
    private static final int RECYCLE_CLEARED_FLAG = 2;

    @Resource
    private SysContractCategoryRelationService categoryRelationService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private I18nConverter i18nConverter;
    @Resource
    private SysCodeRuleBillService codeRuleBillService;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    /**
     * 分页查询，权限范围由合同实际菜单确定，不接受客户端注入。
     */
    public BaseResult<Page<ContractRespVo>> pageContract(SysContractPageReqVo reqVo) {
        setData(reqVo);
        Page<ContractRespVo> page = baseMapper.pageContract(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
        enrich(page.getRecords(), reqVo.getContractType());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 强制查询回收站，沿用合同分页的数据权限和筛选。
     */
    public BaseResult<Page<ContractRespVo>> pageRecycle(SysContractPageReqVo reqVo) {
        reqVo.setRecycle(true);
        return pageContract(reqVo);
    }

    /**
     * 已使用分类漏斗与列表共享数据范围和回收站条件。
     */
    public BaseResult<Page<ContractCategoryRespVo>> getBoundCategoryList(SysContractPageReqVo reqVo) {
        setData(reqVo);
        return BaseResult.ofSuccess(baseMapper.selectBoundCategoryList(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo));
    }

    /**
     * 来源订单查询保留分页，兼容历史多合同。
     */
    public BaseResult<Page<ContractRespVo>> getContractByBill(SysContractByBillReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        reqVo.setUserId(simpleUser.getUserId());
        reqVo.setUserIdsPermission(queryScope(ContractTypeEnum.BUSINESS.getValue()));
        if (reqVo.getBillType() != null && ContractBusinessCategoryEnum.fromBillType(reqVo.getBillType()) == null) {
            throw new ServiceException(FmsErrorCode.CONTRACT_SOURCE_INVALID);
        }
        Page<ContractRespVo> page = baseMapper.selectContractByBill(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()), reqVo);
        enrich(page.getRecords(), ContractTypeEnum.BUSINESS.getValue());
        return BaseResult.ofSuccess(page);
    }

    /**
     * 详情返回独立 VO，不暴露创建审计字段；兼容回收站查看。
     */
    public BaseResult<ContractDetailRespVo> detail(Long id) {
        SysContract contract = getContract(id, false);
        requireAccess(contract, "view");
        ContractRespVo record = baseMapper.selectContractDetail(id, contract.getOrgId());
        if (record == null) {
            throw new ServiceException(FmsErrorCode.CONTRACT_NOT_EXIST);
        }
        enrich(List.of(record), contract.getContractType());
        return BaseResult.ofSuccess(BeanUtil.copyProperties(record, ContractDetailRespVo.class));
    }

    /**
     * 查询当前组织下来源单据关联的有效业务合同附件。
     */
    @Transactional(readOnly = true)
    public BaseResult<List<BizFileResp>> listFiles(Long billId, Integer billType) {
        if (!JHLongUtil.isNotNullOrZero(billId)) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Long orgId = simpleUser.getOrgId();
        List<Long> contractIds = lambdaQuery().select(SysContract::getContractId)
                .eq(SysContract::getOrgId, orgId)
                .eq(SysContract::getContractType, ContractTypeEnum.BUSINESS.getValue())
                .eq(SysContract::getBillId, billId)
                .eq(billType != null, SysContract::getBillType, billType)
                .list().stream().map(SysContract::getContractId).toList();
        if (contractIds.isEmpty()) {
            return BaseResult.ofSuccess(List.of());
        }
        List<BizFileResp> fileResps = fileRelatedSearchService.queryFileRespByObj(contractIds, null);
        if (fileResps.isEmpty()) {
            return BaseResult.ofSuccess(List.of());
        }
        fileResps = fileResps.stream().sorted(Comparator.comparing(BizFileResp::getCreateTime).reversed()).collect(Collectors.toList());
        return BaseResult.ofSuccess(fileResps);
    }


    /**
     * 锁定合同后增量保存附件，与归档、删除和合同编辑串行。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> updateFiles(BizFileReq fileReq) {
        SysContract contract = getContract(fileReq.getObjId(), true);
        requireEditable(contract);

        fileReq.setAddFileList(buildFileAdditions(fileReq.getAddFileList()));
        saveFiles(fileReq, contract);
        return BaseResult.ofSuccess(contract.getContractId());
    }

    /**
     * 手动新增，来源数据只由后端读取。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> addContract(SysContractReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        SysContract contract = BeanUtil.copyProperties(reqVo, SysContract.class);
        contract.setContractId(IdWorker.getId());
        contract.setOrgId(simpleUser.getOrgId());
        contract.setPreparedBy(simpleUser.getUserId());
        if (Objects.isNull(reqVo.getRecordSource())) {
            // 0新建，1生成
            contract.setRecordSource(BizOrderSourceEnum.CREATE.getValue());
        }
        contract.setArchiveStatus(0);
        List<Long> categoryIds = reqVo.getCategoryIdList();
        if (ContractTypeEnum.BUSINESS.getValue().equals(contract.getContractType())) {
            ContractSourceBillVo source = sourceBill(contract.getBillType(), contract.getBillId(), true);
            requireEligible(source);
            checkBillConflicts(contract);
            fillSource(contract, source);
            if (CharSequenceUtil.isBlank(contract.getContractCode())) {
                contract.setContractCode(source.getBillCode());
            }
            categoryIds = fixedCategory(contract.getBillType(), contract.getOrgId());
        } else {
            clearSource(contract);
            if (contract.getAgreementDate() == null) {
                contract.setAgreementDate(new Date());
            }
            if (contract.getBillDate() == null) {
                contract.setBillDate(new Date());
            }
            contract.setContractCode(codeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(
                    ContractTypeEnum.ADMINISTRATIVE.getValue().equals(contract.getContractType()) ? SysRuleBillCodeEnum.CONTRACT_ADMINISTRATIVE : SysRuleBillCodeEnum.CONTRACT_COMMERCIAL,
                    ContractTypeEnum.ADMINISTRATIVE.getValue().equals(contract.getContractType()) ? BizSourceBillTypeEnum.CONTRACT_ADMINISTRATIVE : BizSourceBillTypeEnum.CONTRACT_COMMERCIAL,
                    contract.getContractId(), contract.getContractCode(), simpleUser.getOrgId(), simpleUser.getTenantId())));
        }
        if (CharSequenceUtil.isBlank(contract.getSigningEntity())) {
            contract.setSigningEntity(SecurityUtil.getUser().getOrgName());
        }
        validate(contract);
        checkUnique(contract);
        baseMapper.insert(contract);
        categoryRelationService.upsert(contract.getContractId(), categoryIds, contract.getContractType());
        saveFiles(reqVo.getFileReq(), contract);
        return BaseResult.ofSuccess();
    }

    /**
     * 修改已有合同；不可变来源字段及归档状态在后端兜底。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> updateContract(SysContractReqVo reqVo) {
        SysContract old = getContract(reqVo.getContractId(), true);
        requireAccess(old, "edit");
        requireEditable(old);
        if (!Objects.equals(old.getContractType(), reqVo.getContractType())
                || changed(reqVo.getBillType(), old.getBillType()) || changed(reqVo.getBillId(), old.getBillId())
                || changed(reqVo.getBillCode(), old.getBillCode())
                || changed(reqVo.getBillSourceCreateBy(), old.getBillSourceCreateBy())
                || changed(reqVo.getBillSourceCreateName(), old.getBillSourceCreateName())) {
            throw new ServiceException(FmsErrorCode.CONTRACT_READ_ONLY_FIELD);
        }
        if (ContractTypeEnum.BUSINESS.getValue().equals(old.getContractType()) && changed(reqVo.getBillDate(), old.getBillDate())) {
            throw new ServiceException(FmsErrorCode.CONTRACT_READ_ONLY_FIELD);
        }
        if (ContractTypeEnum.BUSINESS.getValue().equals(old.getContractType()) && reqVo.getCategoryIdList() != null) {
            List<ContractRespVo> categories = baseMapper.selectCategoryByContractIds(List.of(old.getContractId()));
            Set<Long> current = categories.isEmpty() ? Set.of() : categories.get(0).getCategoryInfoList().stream()
                    .map(ContractCategoryRespVo::getCategoryId).collect(Collectors.toSet());
            if (!current.equals(new HashSet<>(reqVo.getCategoryIdList()))) {
                throw new ServiceException(FmsErrorCode.CONTRACT_READ_ONLY_FIELD);
            }
        }
        SysContract contract = BeanUtil.copyProperties(reqVo, SysContract.class);
        contract.setOrgId(old.getOrgId());
        contract.setBillType(old.getBillType());
        contract.setBillId(old.getBillId());
        contract.setBillCode(old.getBillCode());
        contract.setBillSourceCreateBy(old.getBillSourceCreateBy());
        contract.setBillSourceCreateName(old.getBillSourceCreateName());
        if (ContractTypeEnum.BUSINESS.getValue().equals(old.getContractType())) {
            contract.setBillDate(old.getBillDate());
        }
        contract.setPreparedBy(old.getPreparedBy());
        contract.setSubmitBy(old.getSubmitBy());
        contract.setRecordSource(old.getRecordSource());
        if (CharSequenceUtil.isBlank(contract.getContractCode())) {
            contract.setContractCode(old.getContractCode());
        }
        validate(contract);
        checkUnique(contract);
        baseMapper.updateById(contract);
        if (!ContractTypeEnum.BUSINESS.getValue().equals(old.getContractType())) {
            categoryRelationService.upsert(contract.getContractId(), reqVo.getCategoryIdList(), contract.getContractType());
        }
        saveFiles(reqVo.getFileReq(), old);
        return BaseResult.ofSuccess();
    }

    /**
     * 删除只进入回收站，分类和附件引用全部保留。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> deleteContract(List<Long> idList) {
        return changeState(idList, "delete");
    }

    /**
     * 仅清空当前组织、合同类型及用户数据权限内的回收站记录。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> clearRecycle(Integer contractType) {
        SysContractPageReqVo scope = new SysContractPageReqVo();
        scope.setContractType(contractType);
        scope.setRecycle(true);
        setData(scope);
        return BaseResult.ofSuccess(baseMapper.clearRecycle(scope, RECYCLE_CLEARED_FLAG));
    }

    /**
     * 批量归档合同。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> archive(List<Long> idList) {
        return changeState(idList, "archive");
    }

    /**
     * 取消归档必须具备独立操作权限。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> unarchive(List<Long> idList) {
        return changeState(idList, "unarchive");
    }

    /**
     * 恢复检查来源与编号冲突，不覆盖现有合同。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> restore(List<Long> idList) {
        return changeState(idList, "restore");
    }

    /**
     * 提交与审批通过共用入口；submitted 表示本次为正式提交，用于识别真实提交人。
     * 只在业务流转事务内调用，不主动扫描或补建历史缺失合同。
     */
    @Transactional(rollbackFor = Exception.class)
    public void tryGenerateBusinessContract(Integer billType, Long billId, boolean submitted) {
        ContractSourceBillVo source = sourceBill(billType, billId, true);
        if (!eligible(source)) {
            return;
        }
        if (!submitted && (source.getInstanceId() == null || source.getInstanceId() <= 0L)) {
            // 免审回调没有流程发起人，延后到正式提交完成后使用实际提交人生成。
            return;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 含回收站的当前读：用户删除后不自动复活，也不能覆盖手工维护的合同。
        if (!baseMapper.selectBillContracts(billType, billId, simpleUser.getOrgId()).isEmpty()) {
            return;
        }
        SysContract contract = new SysContract();
        contract.setContractId(IdWorker.getId());
        contract.setOrgId(simpleUser.getOrgId());
        contract.setContractType(ContractTypeEnum.BUSINESS.getValue());
        contract.setRecordSource(BizOrderSourceEnum.GENERATE.getValue());
        contract.setArchiveStatus(0);
        fillSource(contract, source);
        contract.setContractCode(source.getBillCode());
        contract.setContractName(Objects.requireNonNull(ContractBusinessCategoryEnum.fromBillType(billType)).getName() + source.getBillCode());
        contract.setContractEntity(source.getContractEntity());
        contract.setSigningEntity(source.getOrgName());
        Long submitBy = submitted ? simpleUser.getUserId() : source.getSubmitBy();
        if (!JHLongUtil.isNotNullOrZero(submitBy)) {
            // 审批回调禁止以当前审批人冒充来源提交人。
            throw new ServiceException(FmsErrorCode.CONTRACT_SOURCE_INVALID);
        }
        contract.setSubmitBy(submitBy);
        contract.setPreparedBy(submitBy);
        validate(contract);
        checkUnique(contract);
        baseMapper.insert(contract);
        categoryRelationService.upsert(contract.getContractId(), fixedCategory(billType, simpleUser.getOrgId()), ContractTypeEnum.BUSINESS.getValue());
    }

    /**
     * 统一文件对象编号映射。
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Set.of();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Set<FileTypeModel> result = new HashSet<>();
        for (SysContract contract : list(new LambdaQueryWrapper<SysContract>()
                .eq(SysContract::getOrgId, simpleUser.getOrgId()).in(SysContract::getContractId, ids))) {
            FileTypeModel model = new FileTypeModel();
            model.setObjId(contract.getContractId());
            model.setCode(contract.getContractCode());
            result.add(model);
        }
        return result;
    }

    private void setData(SysContractPageReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        reqVo.setUserId(simpleUser.getUserId());
        reqVo.setUserIdsPermission(queryScope(reqVo.getContractType()));
        if (reqVo.getCreateTimeEnd() != null) {
            reqVo.setCreateTimeEnd(DateUtil.endOfDay(reqVo.getCreateTimeEnd()));
        }
        if (JHLongUtil.isNotNullOrZero(reqVo.getCategoryId())) {
            List<Long> ids = new ArrayList<>(reqVo.getCategoryIdList() == null ? List.of() : reqVo.getCategoryIdList());
            ids.add(reqVo.getCategoryId());
            reqVo.setCategoryIdList(ids);
        }
    }

    private void enrich(List<ContractRespVo> records, Integer contractType) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> ids = records.stream().map(ContractRespVo::getContractId).toList();
        Map<Long, ContractRespVo> categories = baseMapper.selectCategoryByContractIds(ids).stream()
                .collect(Collectors.toMap(ContractRespVo::getContractId, value -> value));
        Map<Long, List<BizFileResp>> files = fileRelatedSearchService.getFullFileMapByObjId(ids, convertObjType(contractType));
        for (ContractRespVo record : records) {
            ContractRespVo category = categories.get(record.getContractId());
            if (category != null && category.getCategoryInfoList() != null) {
                record.setCategoryIdList(category.getCategoryInfoList().stream().map(ContractCategoryRespVo::getCategoryId).toList());
                record.setCategoryNameList(category.getCategoryInfoList().stream().map(ContractCategoryRespVo::getCategoryCnName).toList());
            }
            List<BizFileResp> attachments = files.getOrDefault(record.getContractId(), List.of());
            record.setFileList(attachments.stream().sorted(Comparator.comparing(BizFileResp::getCreateTime).reversed()).toList());
            if (Objects.equals(CommonConstants.SYSTEM_BY, record.getCreateBy())) {
                record.setCreateName(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, UserLocaleContextHolder.getLocale()));
            }
        }
    }

    private BaseResult<Integer> changeState(List<Long> idList, String action) {
        if (CollUtil.isEmpty(idList) || idList.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id))) {
            throw new ServiceException(FmsErrorCode.CONTRACT_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        for (Long id : idList.stream().distinct().sorted().toList()) {
            SysContract contract = getContract(id, false);
            requireAccess(contract, action);
            if ("restore".equals(action) && ContractTypeEnum.BUSINESS.getValue().equals(contract.getContractType())
                    && JHLongUtil.isNotNullOrZero(contract.getBillId())) {
                sourceBill(contract.getBillType(), contract.getBillId(), true);
                checkBillConflicts(contract);
            }
            contract = getContract(id, true);
            boolean deleted = NormalDeleteEnum.DELETED.getKey().equals(contract.getDeleteFlag());
            if (deleted != "restore".equals(action)) {
                throw new ServiceException(FmsErrorCode.CONTRACT_RECYCLE_STATE_INVALID);
            }
            if (!"unarchive".equals(action) && Integer.valueOf(1).equals(contract.getArchiveStatus())) {
                if ("archive".equals(action)) {
                    continue;
                }
                throw new ServiceException(FmsErrorCode.CONTRACT_ARCHIVED);
            }
            if ("unarchive".equals(action) && !Integer.valueOf(1).equals(contract.getArchiveStatus())) {
                continue;
            }
            if ("restore".equals(action)) {
                checkUnique(contract);
            }
            if (baseMapper.changeState(id, simpleUser.getOrgId(), action, simpleUser.getUserId()) != 1) {
                throw new ServiceException(FmsErrorCode.CONTRACT_RECYCLE_STATE_INVALID);
            }
        }
        return BaseResult.ofSuccess();
    }

    private SysContract getContract(Long id, boolean lock) {
        if (!JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(FmsErrorCode.CONTRACT_NOT_EXIST);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        SysContract contract = baseMapper.selectIncludingDeleted(id, simpleUser.getOrgId(), lock);
        if (contract == null) {
            throw new ServiceException(FmsErrorCode.CONTRACT_NOT_EXIST);
        }
        return contract;
    }

    private ContractSourceBillVo sourceBill(Integer type, Long id, boolean lock) {
        if (ContractBusinessCategoryEnum.fromBillType(type) == null || !JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(FmsErrorCode.CONTRACT_SOURCE_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        ContractSourceBillVo source = baseMapper.selectSourceBill(type, id, simpleUser.getOrgId(), lock);
        if (source == null) {
            throw new ServiceException(FmsErrorCode.CONTRACT_SOURCE_INVALID);
        }
        return source;
    }

    private boolean eligible(ContractSourceBillVo source) {
        return source != null
                && (BizOrderStatusEnum.EXECUTE.getValue().equals(source.getBillStatus())
                || BizOrderStatusEnum.COMPLETED.getValue().equals(source.getBillStatus()))
                && PcsFlowStateEnum.agree(source.getFlowState());
    }

    private void requireEligible(ContractSourceBillVo source) {
        if (!eligible(source)) {
            throw new ServiceException(FmsErrorCode.CONTRACT_SOURCE_INVALID);
        }
    }

    private void fillSource(SysContract contract, ContractSourceBillVo source) {
        contract.setBillId(source.getBillId());
        contract.setBillType(source.getBillType());
        contract.setBillCode(source.getBillCode());
        contract.setBillDate(source.getBillDate());
        contract.setBillSourceCreateBy(source.getPreparedBy());
        contract.setBillSourceCreateName(source.getPreparedName());
        contract.setSubmitBy(source.getSubmitBy());
        if (contract.getAgreementDate() == null) {
            contract.setAgreementDate(source.getBillDate());
        }
        if (CharSequenceUtil.isBlank(contract.getContractEntity())) {
            contract.setContractEntity(source.getContractEntity());
        }
    }

    private void clearSource(SysContract contract) {
        contract.setBillType(null);
        contract.setBillId(null);
        contract.setBillCode(null);
        contract.setBillSourceCreateBy(null);
        contract.setBillSourceCreateName(null);
    }

    private List<Long> fixedCategory(Integer billType, Long orgId) {
        ContractBusinessCategoryEnum category = Objects.requireNonNull(ContractBusinessCategoryEnum.fromBillType(billType));
        Long id = baseMapper.selectFixedCategory(orgId, category.getCode(), category.getCodePattern());
        if (!JHLongUtil.isNotNullOrZero(id)) {
            throw new ServiceException(FmsErrorCode.CONTRACT_CATEGORY_NOT_EXISTS);
        }
        return List.of(id);
    }

    /**
     * 新增和恢复共用订单锁下的有效合同校验，历史合同也不能重复恢复。
     */
    private void checkBillConflicts(SysContract contract) {
        for (SysContract other : baseMapper.selectBillContracts(contract.getBillType(), contract.getBillId(), contract.getOrgId())) {
            if (!Objects.equals(other.getContractId(), contract.getContractId())
                    && NormalDeleteEnum.NORMAL.getKey().equals(other.getDeleteFlag())) {
                throw new ServiceException(FmsErrorCode.CONTRACT_BILL_ALREADY_BOUND);
            }
        }
    }

    private void validate(SysContract contract) {
        if ((!BizOrderSourceEnum.GENERATE.getValue().equals(contract.getRecordSource()) && CharSequenceUtil.isBlank(contract.getContractName()))
                || CharSequenceUtil.isBlank(contract.getContractCode()) || CharSequenceUtil.isBlank(contract.getContractEntity())
                || CharSequenceUtil.isBlank(contract.getSigningEntity()) || contract.getAgreementDate() == null
                || CharSequenceUtil.length(contract.getContractCode()) > 255 || CharSequenceUtil.length(contract.getContractName()) > 512
                || CharSequenceUtil.length(contract.getContractEntity()) > 256 || CharSequenceUtil.length(contract.getSigningEntity()) > 255) {
            throw new ServiceException(FmsErrorCode.CONTRACT_REQUIRED_FIELD);
        }
        Date start = contract.getContractStartDate();
        Date end = contract.getContractEndDate();
        if ((start == null) != (end == null) || start != null && start.after(end)) {
            throw new ServiceException(FmsErrorCode.CONTRACT_PERIOD_INVALID);
        }
    }

    private void checkUnique(SysContract contract) {
        LambdaQueryWrapper<SysContract> wrapper = new LambdaQueryWrapper<SysContract>()
                .eq(SysContract::getOrgId, contract.getOrgId()).eq(SysContract::getContractType, contract.getContractType())
                .eq(SysContract::getContractCode, contract.getContractCode()).ne(SysContract::getContractId, contract.getContractId());
        if (baseMapper.selectCount(wrapper) > 0) {
            throw new ServiceException(FmsErrorCode.E70904);
        }
        if (CharSequenceUtil.isNotBlank(contract.getContractName()) && baseMapper.selectCount(new LambdaQueryWrapper<SysContract>()
                .eq(SysContract::getOrgId, contract.getOrgId()).eq(SysContract::getContractType, contract.getContractType())
                .eq(SysContract::getContractName, contract.getContractName()).ne(SysContract::getContractId, contract.getContractId())) > 0) {
            throw new ServiceException(FmsErrorCode.CONTRACT_NAME_EXIST);
        }
    }

    /**
     * 用上传回执中的 ID 和 MD5 核对现存文件，去重后绑定。
     */
    private List<SysFileRelated> buildFileAdditions(List<SysFileRelated> files) {
        if (CollUtil.isEmpty(files)) {
            return List.of();
        }
        if (files.stream().anyMatch(file -> file == null || !JHLongUtil.isNotNullOrZero(file.getFileId())
                || CharSequenceUtil.isBlank(file.getMd5Code()))) {
            throw new ServiceException(FileErrorCode.FILE_NOT_EXIST);
        }
        List<Long> ids = files.stream().map(SysFileRelated::getFileId).distinct().toList();
        Map<Long, SysFile> uploadedFiles = sysFileService.selectUnDelFileByFileIds(ids).stream()
                .collect(Collectors.toMap(SysFile::getFileId, file -> file));
        Set<Long> addedIds = new HashSet<>();
        List<SysFileRelated> additions = new ArrayList<>();
        for (SysFileRelated request : files) {
            SysFile file = uploadedFiles.get(request.getFileId());
            if (file == null || !request.getMd5Code().equals(file.getMd5Code())) {
                throw new ServiceException(FileErrorCode.FILE_NOT_EXIST);
            }
            if (addedIds.add(file.getFileId())) {
                SysFileRelated related = new SysFileRelated().withFileId(file.getFileId());
                related.setFileRealName(file.getFileRealName());
                additions.add(related);
            }
        }
        return additions;
    }

    /**
     * 合同附件只允许新增和解绑，解绑前校验关联归属。
     */
    private void saveFiles(BizFileReq fileReq, SysContract contract) {
        if (fileReq == null) {
            return;
        }
        if (CollUtil.isNotEmpty(fileReq.getUpdateFileList())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Long contractId = contract.getContractId();
        Integer objType = convertObjType(contract.getContractType());
        fileReq.setObjId(contractId);
        fileReq.setObjType(objType);
        sysFileService.updateFileRelated(List.of(fileReq));
    }

    private void requireEditable(SysContract contract) {
        if (!NormalDeleteEnum.NORMAL.getKey().equals(contract.getDeleteFlag())) {
            throw new ServiceException(FmsErrorCode.CONTRACT_RECYCLE_STATE_INVALID);
        }
        if (Integer.valueOf(1).equals(contract.getArchiveStatus())) {
            throw new ServiceException(FmsErrorCode.CONTRACT_ARCHIVED);
        }
    }

    private void requireAccess(SysContract contract, String action) {
        Long owner = ContractTypeEnum.BUSINESS.getValue().equals(contract.getContractType()) && contract.getSubmitBy() != null
                ? contract.getSubmitBy() : contract.getPreparedBy() == null ? contract.getCreateBy() : contract.getPreparedBy();
        requireOwnerAccess(contract.getContractType(), owner);
    }

    private void requireOwnerAccess(Integer type, Long owner) {
        List<Long> scope = queryScope(type);
        if (scope != null && !scope.contains(owner)) {
            throw new ServiceException(FmsErrorCode.CONTRACT_PERMISSION_DENIED);
        }
    }

    private List<Long> queryScope(Integer type) {
        if (Boolean.TRUE.equals(SecurityUtil.getUser().getIsTenantAdmin())) {
            return null;
        }
        Long menuId = baseMapper.selectMenuId(permissionPrefix(type));
        if (!JHLongUtil.isNotNullOrZero(menuId)) {
            throw new ServiceException(FmsErrorCode.CONTRACT_PERMISSION_DENIED);
        }
        Set<Long> scope = roleDataPermissionService.getCurrentUserAuthScopeUser(SecurityUtil.getUser(), String.valueOf(menuId));
        if (scope.contains(DataScopeEnum.ALL.getKey().longValue())) {
            return null;
        }
        return scope.isEmpty() ? List.of(Long.MIN_VALUE) : new ArrayList<>(scope);
    }

    private String permissionPrefix(Integer type) {
        if (ContractTypeEnum.ADMINISTRATIVE.getValue().equals(type)) {
            return "fms:contract:administrative";
        }
        if (ContractTypeEnum.BUSINESS.getValue().equals(type)) {
            return "fms:contract:business";
        }
        if (ContractTypeEnum.COMMERCIAL.getValue().equals(type)) {
            return "fms:contract:commercial";
        }
        throw new ServiceException(FmsErrorCode.CONTRACT_READ_ONLY_FIELD);
    }

    private Integer convertObjType(Integer type) {
        return ContractTypeEnum.ADMINISTRATIVE.getValue().equals(type) ? FileObjTypeEnum.CONTRACT_ADMINISTRATIVE.getObjType()
                : ContractTypeEnum.BUSINESS.getValue().equals(type) ? FileObjTypeEnum.CONTRACT_BUSINESS.getObjType() : FileObjTypeEnum.CONTRACT_COMMERCIAL.getObjType();
    }

    private boolean changed(Object request, Object stored) {
        return request != null && !Objects.equals(request, stored);
    }
}
