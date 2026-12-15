package com.huake.erp.common.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.bp.dao.BpContactRecordMapper;
import com.huake.erp.bp.entity.BpCarrierArchivesBase;
import com.huake.erp.bp.entity.BpDealingsArchivesBase;
import com.huake.erp.bp.entity.BpSupplierArchivesBase;
import com.huake.erp.bp.service.BpCarrierArchivesService;
import com.huake.erp.bp.service.BpDealingsArchivesService;
import com.huake.erp.bp.service.BpSupplierArchivesService;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.dao.ArchiveMainChatRelationMapper;
import com.huake.erp.common.dao.BizBillMigrationRecordMapper;
import com.huake.erp.common.entity.BizBillMigrationRecord;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.req.RecordMigrationReqVo;
import com.huake.erp.common.vo.resp.RecordMigrationDetailRespVo;
import com.huake.erp.crm.dao.CrmContactRecordMapper;
import com.huake.erp.crm.dao.CrmGuidingSuggestionMapper;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.service.CrmCustomerBaseService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.BizOrderPermissionVo;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.user.service.IPanoramaService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 跟进记录迁移服务实现类
 * 处理各类档案（客户、供货商、承运商、服务商）及其绑定的关联记录的指针平移
 */
@Slf4j
@Service
@PanoramaTemplateData(billTypes = {BizSourceBillTypeEnum.CRM_FOLLOWUP_MIGRATE, BizSourceBillTypeEnum.SUPPLIER_FOLLOWUP_MIGRATE,
        BizSourceBillTypeEnum.CARRIER_FOLLOWUP_MIGRATE, BizSourceBillTypeEnum.CORRESPONDENT_FOLLOWUP_MIGRATE})
public class RecordMigrationService extends AbstractOrderQueryService<BizBillMigrationRecordMapper, BizBillMigrationRecord> implements IPanoramaService {

    @Resource
    private CrmContactRecordMapper crmContactRecordMapper;

    @Resource
    private CrmGuidingSuggestionMapper crmGuidingSuggestionMapper;

    @Resource
    private BpContactRecordMapper bpContactRecordMapper;

    @Resource
    private ArchiveMainChatRelationMapper archiveMainChatRelationMapper;

    @Resource
    private BizBillMigrationRecordMapper migrationRecordMapper;

    @Resource
    private ProcessOperation processOperation;
    @Resource
    private CrmCustomerBaseService crmCustomerBaseService;
    @Resource
    private BpSupplierArchivesService bpSupplierArchivesService;
    @Resource
    private BpCarrierArchivesService bpCarrierArchivesService;
    @Resource
    private BpDealingsArchivesService bpDealingsArchivesService;
    @Resource
    private SysContactService sysContactService;

    /**
     * 查询迁移单详情，含预计迁移记录数量
     *
     * @param migrationId 迁移单ID
     * @return 迁移单详情
     */
    public BaseResult<RecordMigrationDetailRespVo> getDetail(Long migrationId) {
        BizBillMigrationRecord migrationRecord = migrationRecordMapper.selectByMigrationId(migrationId);
        // 单据属于其它组织时按无数据处理，避免用其它组织的单号查看单据
        if (migrationRecord == null
                || !Objects.equals(migrationRecord.getOrgId(), SecurityUtil.getUser().getOrgId())) {
            return BaseResult.ofFail(CommonErrorCode.NOT_EXIST);
        }

        RecordMigrationDetailRespVo vo = BeanUtil.copyProperties(migrationRecord, RecordMigrationDetailRespVo.class);
        // 按记录类型+档案类型，计算预计迁移数量
        vo.setEstimatedCount(countEstimated(migrationRecord));
        // 填充原对象名称、原联系人名称、目标对象名称、目标联系人名称
        fillObjNameAndContactName(vo);

        return BaseResult.ofSuccess(vo);
    }

    private void fillObjNameAndContactName(RecordMigrationDetailRespVo vo) {
        Integer archiveType = vo.getArchiveType();
        BizSourceBillTypeEnum billTypeEnum = BizSourceBillTypeEnum.getByValue(archiveType);
        List<Long> objIds = Lists.newArrayList(vo.getSourceObjId(), vo.getTargetObjId());
        Map<Long, String> objNameMap = new HashMap<>();
        switch (billTypeEnum) {
            case CUSTOMER:
                List<CrmCustomerBase> crmCustomerBases = crmCustomerBaseService.getCustomerByCustomerIds(objIds);
                if (CollUtil.isNotEmpty(crmCustomerBases)) {
                    objNameMap = crmCustomerBases.stream().collect(Collectors.toMap(CrmCustomerBase::getCustomerId, CrmCustomerBase::getCustomerName));
                }
                break;
            case SUPPLIER:
                List<BpSupplierArchivesBase> supplierArchivesBases = bpSupplierArchivesService.listByIds(objIds);
                if (CollUtil.isNotEmpty(supplierArchivesBases)) {
                    objNameMap = supplierArchivesBases.stream().collect(Collectors.toMap(BpSupplierArchivesBase::getSupplierId, BpSupplierArchivesBase::getSupplierName));
                }
                break;
            case CARRIER:
                List<BpCarrierArchivesBase> carrierArchivesBases = bpCarrierArchivesService.listByIds(objIds);
                if (CollUtil.isNotEmpty(carrierArchivesBases)) {
                    objNameMap = carrierArchivesBases.stream().collect(Collectors.toMap(BpCarrierArchivesBase::getCarrierId, BpCarrierArchivesBase::getCarrierName));
                }
                break;
            case CORRESPONDENT:
                List<BpDealingsArchivesBase> dealingsArchivesBases = bpDealingsArchivesService.listByIds(objIds);
                if (CollUtil.isNotEmpty(dealingsArchivesBases)) {
                    objNameMap = dealingsArchivesBases.stream().collect(Collectors.toMap(BpDealingsArchivesBase::getDealingsId, BpDealingsArchivesBase::getDealingsName));
                }
                break;
            default:
                log.warn("不支持的档案类型：{}", archiveType);
                break;
        }
        // 联系人module
        List<Long> contactIds = Lists.newArrayList(vo.getSourceContactId(), vo.getTargetContactId());
        Map<Long, String> contactNameMap = new HashMap<>();
        List<SysContact> sysContacts = sysContactService.listByIds(contactIds);
        if (CollUtil.isNotEmpty(sysContacts)) {
            contactNameMap = sysContacts.stream().collect(Collectors.toMap(SysContact::getContactId, SysContact::getContactName));
        }
        vo.setSourceObjName(objNameMap.getOrDefault(vo.getSourceObjId(), ""));
        vo.setTargetObjName(objNameMap.getOrDefault(vo.getTargetObjId(), ""));
        vo.setSourceContactName(contactNameMap.getOrDefault(vo.getSourceContactId(), ""));
        vo.setTargetContactName(contactNameMap.getOrDefault(vo.getTargetContactId(), ""));
    }

    /**
     * 根据迁移单记录，计算预计迁移记录数量（非精确值）
     */
    private int countEstimated(BizBillMigrationRecord record) {
        Integer recordType = record.getRecordType();
        Integer archiveType = record.getArchiveType();

        if (recordType == 1) { // 沟通记录
            return archiveMainChatRelationMapper.countForMigration(
                    record.getSourceObjId(),
                    record.getSourceContactId(),
                    archiveType,
                    record.getStartTime(),
                    record.getEndTime());
        } else if (recordType == 2) { // 联系记录
            if (BizSourceBillTypeEnum.CUSTOMER.getValue().equals(archiveType)) {
                return crmContactRecordMapper.countForMigration(
                        record.getSourceObjId(),
                        record.getSourceContactId(),
                        record.getStartTime(),
                        record.getEndTime());
            } else {
                Integer objType = getBpObjTypeByArchiveType(archiveType);
                if (objType == null) {
                    return 0;
                }
                return bpContactRecordMapper.countForMigration(
                        record.getSourceObjId(),
                        record.getSourceContactId(),
                        objType,
                        record.getStartTime(),
                        record.getEndTime());
            }
        } else if (recordType == 3) { // 指导建议（仅 CRM 客户）
            if (BizSourceBillTypeEnum.CUSTOMER.getValue().equals(archiveType)) {
                return crmGuidingSuggestionMapper.countForMigration(
                        record.getSourceObjId(),
                        record.getStartTime(),
                        record.getEndTime());
            }
        }
        return 0;
    }

    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> executeMigration(RecordMigrationReqVo reqVo) {
        // 校验并格式化入参
        Date endTime = reqVo.getEndTime();
        validAndFormatReq(reqVo);

        // 校验审批流程ID
        if (reqVo.getInstanceId() == null) {
            return BaseResult.ofFail(CommonErrorCode.INSTANCE_ID_NOT_BE_NULL);
        }

        SecurityUserInfo user = SecurityUtil.getUser();

        // 生成迁移单唯一ID，编号按日按组织自增：QY-{yyMMdd}-{seq:03d}
        Long migrationId = IdWorker.getId();
        int todayCount = migrationRecordMapper.countTodayByOrgId(user.getOrgId(), user.getTenantId());
        String dateStr = DateUtil.format(new Date(), "yyMMdd");
        String migrationCode = String.format("QY-%s-%03d", dateStr, todayCount + 1);

        // 持久化迁移参数
        BizBillMigrationRecord record = new BizBillMigrationRecord();
        record.setMigrationId(migrationId);
        record.setMigrationCode(migrationCode);
        record.setOrgId(user.getOrgId());
        record.setCreateName(user.getRealName());
        record.setArchiveType(reqVo.getArchiveType());
        record.setRecordType(reqVo.getRecordType());
        record.setSourceObjId(reqVo.getSourceObjId());
        record.setSourceContactId(reqVo.getSourceContactId());
        record.setTargetObjId(reqVo.getTargetObjId());
        record.setTargetContactId(reqVo.getTargetContactId());
        record.setStartTime(reqVo.getStartTime());
        record.setEndTime(DateUtil.parse(DateUtil.format(endTime, "yyyy-MM-dd 23:59:59")));
        record.setInstanceId(reqVo.getInstanceId());
        record.setFlowStatus(PcsFlowStateEnum.PENDING.getCode());
        migrationRecordMapper.insert(record);

        // 发起审批流程
        processOperation.createProcess(buildPcsSubmitParam(record))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedAfter)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectAfter)
                .setStateColumn(BizBillMigrationRecord::getFlowStatus)
                .start();

        log.info("提交跟进记录迁移审批流成功: migrationId={}, migrationCode={}", migrationId, migrationCode);
        return BaseResult.ofSuccess();
    }

    /**
     * 审批通过回调：执行实际的数据迁移
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedAfter(Long migrationId) {
        log.info("RecordMigration approved after, migrationId={}", migrationId);
        BizBillMigrationRecord record = migrationRecordMapper.selectByMigrationId(migrationId);
        if (record == null) {
            log.error("RecordMigration approved after: record not found, migrationId={}", migrationId);
            return PcsBizEventResult.fail(CommonErrorCode.NOT_EXIST);
        }

        // 更新审批状态
        record.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        migrationRecordMapper.updateById(record);

        // 将持久化记录转为迁移请求参数并执行迁移
        RecordMigrationReqVo reqVo = buildReqVoFromRecord(record);
        doExecuteMigration(reqVo);
        log.info("RecordMigration approved after executed, migrationId={}", migrationId);
        return PcsBizEventResult.success();
    }

    /**
     * 审批驳回回调：仅更新状态，不执行迁移
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejectAfter(Long migrationId) {
        log.info("RecordMigration reject after, migrationId={}", migrationId);
        BizBillMigrationRecord migrationRecord = migrationRecordMapper.selectByMigrationId(migrationId);
        if (migrationRecord == null) {
            log.error("RecordMigration reject after: migrationRecord not found, migrationId={}", migrationId);
            return PcsBizEventResult.fail(CommonErrorCode.NOT_EXIST);
        }
        migrationRecord.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        migrationRecordMapper.updateById(migrationRecord);
        return PcsBizEventResult.success();
    }

    // ========================= 私有辅助方法 =========================

    /**
     * 核心迁移执行逻辑（不含校验和格式化）
     */
    public void doExecuteMigration(RecordMigrationReqVo reqVo) {
        Integer archiveType = reqVo.getArchiveType();
        Integer recordType = reqVo.getRecordType();

        /*
         * 记录类型 (recordType) 映射：
         * 1 -> 沟通记录 (对应表：archive_main_chat_relation)
         * 2 -> 联系记录 / 被引用的跟进记录 (对应表：crm_contact_record 或 bp_contact_record)
         * 3 -> 指导建议 (对应表：crm_guiding_suggestion，仅针对 CRM 客户存在)
         */
        if (recordType == 1) { // 1. 沟通记录 (ArchiveMainChatRelation)
            archiveMainChatRelationMapper.updateForMigration(
                    reqVo.getTargetObjId(),
                    reqVo.getTargetContactId(),
                    reqVo.getSourceObjId(),
                    reqVo.getSourceContactId(),
                    archiveType,
                    reqVo.getStartTime(),
                    reqVo.getEndTime()
            );
        } else if (recordType == 2) { // 2. 联系记录 / 被引用的跟进记录
            if (BizSourceBillTypeEnum.CUSTOMER.getValue().equals(archiveType)) { // CRM 客户
                crmContactRecordMapper.updateForMigration(
                        reqVo.getTargetObjId(),
                        reqVo.getTargetContactId(),
                        reqVo.getSourceObjId(),
                        reqVo.getSourceContactId(),
                        reqVo.getStartTime(),
                        reqVo.getEndTime()
                );
            } else if (BizSourceBillTypeEnum.SUPPLIER.getValue().equals(archiveType) ||
                    BizSourceBillTypeEnum.CARRIER.getValue().equals(archiveType) ||
                    BizSourceBillTypeEnum.CORRESPONDENT.getValue().equals(archiveType)) { // BP 供货商、承运商、服务商
                Integer objType = getBpObjTypeByArchiveType(archiveType);
                if (objType != null) {
                    bpContactRecordMapper.updateForMigration(
                            reqVo.getTargetObjId(),
                            reqVo.getTargetContactId(),
                            reqVo.getSourceObjId(),
                            reqVo.getSourceContactId(),
                            objType,
                            reqVo.getStartTime(),
                            reqVo.getEndTime()
                    );
                }
            }
        } else if (recordType == 3) { // 3. 指导建议 (仅存在于 CRM 客户)
            if (BizSourceBillTypeEnum.CUSTOMER.getValue().equals(archiveType)) {
                crmGuidingSuggestionMapper.updateForMigration(
                        reqVo.getTargetObjId(),
                        reqVo.getSourceObjId(),
                        reqVo.getStartTime(),
                        reqVo.getEndTime()
                );
            }
        }
    }

    private void validAndFormatReq(RecordMigrationReqVo reqVo) {
        if (reqVo == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        Integer archiveType = reqVo.getArchiveType();
        Integer recordType = reqVo.getRecordType();
        if (recordType == null || archiveType == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
    }

    /**
     * 根据业务单据大类(BizSourceBillTypeEnum)的取值，
     * 换算成 BP联系记录对应的主体子类型 objType：
     * 0 -> 供货商
     * 1 -> 承运商
     * 2 -> 服务商 / 服务商
     *
     * @param archiveType 单据大枚举类型
     * @return 映射后的BP关联对象类型边界值，未匹配则返回 null
     */
    private Integer getBpObjTypeByArchiveType(Integer archiveType) {
        if (BizSourceBillTypeEnum.SUPPLIER.getValue().equals(archiveType)) {
            return 0; // 供货商
        } else if (BizSourceBillTypeEnum.CARRIER.getValue().equals(archiveType)) {
            return 1; // 承运商
        } else if (BizSourceBillTypeEnum.CORRESPONDENT.getValue().equals(archiveType)) {
            return 2; // 服务商
        }
        return null;
    }

    /**
     * 根据archiveType获取对应的迁移单据类型枚举
     */
    private BizSourceBillTypeEnum getMigrateBillType(Integer archiveType) {
        BizSourceBillTypeEnum type = BizSourceBillTypeEnum.getByValue(archiveType);
        if (type == null) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
        return switch (type) {
            case CUSTOMER -> BizSourceBillTypeEnum.CRM_FOLLOWUP_MIGRATE;
            case SUPPLIER -> BizSourceBillTypeEnum.SUPPLIER_FOLLOWUP_MIGRATE;
            case CARRIER -> BizSourceBillTypeEnum.CARRIER_FOLLOWUP_MIGRATE;
            case CORRESPONDENT -> BizSourceBillTypeEnum.CORRESPONDENT_FOLLOWUP_MIGRATE;
            default -> throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        };
    }

    /**
     * 构建审批流提交参数
     */
    private PcsSubmitParam buildPcsSubmitParam(BizBillMigrationRecord record) {
        BizSourceBillTypeEnum billType = getMigrateBillType(record.getArchiveType());
        PcsSubmitParam p = new PcsSubmitParam();
        p.setModelId(record.getInstanceId());
        p.setFormId(record.getMigrationId());
        p.setFormCode(record.getMigrationCode());
        p.setPreparedBy(record.getCreateBy());
        p.setPreparedName(record.getCreateName());
        p.setBillDate(record.getCreateTime());
        p.setBillType(billType.getValue());
        p.setBizFormData(record);
        return p;
    }

    /**
     * 将持久化迁移单记录转换为迁移请求参数（用于审批通过后执行）
     */
    private RecordMigrationReqVo buildReqVoFromRecord(BizBillMigrationRecord record) {
        RecordMigrationReqVo reqVo = new RecordMigrationReqVo();
        reqVo.setArchiveType(record.getArchiveType());
        reqVo.setRecordType(record.getRecordType());
        reqVo.setSourceObjId(record.getSourceObjId());
        reqVo.setSourceContactId(record.getSourceContactId());
        reqVo.setTargetObjId(record.getTargetObjId());
        reqVo.setTargetContactId(record.getTargetContactId());
        reqVo.setStartTime(record.getStartTime());
        reqVo.setEndTime(record.getEndTime());
        return reqVo;
    }

    @Override
    public boolean isPanoramaPermission(BizOrderPermissionVo permissionVo) {
        return false;
    }

    /**
     * 准备记录迁移，统计预计迁移记录数量
     */
    public int prepareMigration(RecordMigrationReqVo reqVo) {
        reqVo.setStartTime(DateUtil.beginOfDay(reqVo.getStartTime()));
        reqVo.setEndTime(DateUtil.endOfDay(reqVo.getEndTime()));
        BizBillMigrationRecord migrationRecord = BeanUtil.copyProperties(reqVo, BizBillMigrationRecord.class);
        return countEstimated(migrationRecord);
    }
}
