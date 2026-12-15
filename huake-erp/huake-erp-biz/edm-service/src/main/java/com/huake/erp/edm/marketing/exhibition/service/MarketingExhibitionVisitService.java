package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.bp.entity.BpContactRecord;
import com.huake.erp.bp.service.BpContactRecordService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.crm.entity.CrmContactRecord;
import com.huake.erp.crm.service.CrmContactRecordService;
import com.huake.erp.crm.service.CrmOpenPoolService;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionPlanMapper;
import com.huake.erp.edm.marketing.exhibition.dao.MarketingExhibitionVisitRecordMapper;
import com.huake.erp.file.annotation.FileObjTypeData;
import com.huake.erp.file.api.vo.FileTypeModel;
import com.huake.erp.file.service.IFileObjService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.base.constants.ModuleConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.DefaultStatusEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.EdmErrorCode;
import com.huake.erp.model.base.vo.KeywordVo;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlan;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionVisitContact;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionVisitRecord;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitContactReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitDeleteReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitSaveReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitUpdateReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitArchiveCandidateRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitContactRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitPageRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitSaveRespVo;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.entity.SysContact;
import com.huake.erp.model.system.entity.buildin.MAuxiliary;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.req.SysContactVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.ContactTypeFiledValueService;
import com.huake.erp.system.service.SysAuxiliaryService;
import com.huake.erp.system.service.SysContactService;
import com.huake.erp.user.entity.SysDictData;
import com.huake.erp.user.enums.DictDataEnum;
import com.huake.erp.user.service.SysDictTypeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 展会拜访记录 Service。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@Slf4j
@Service
@FileObjTypeData(objType = {FileObjTypeEnum.MARKETING_EXHIBITION_VISIT_CARD, FileObjTypeEnum.MARKETING_EXHIBITION_VISIT_SCENE_PHOTO})
public class MarketingExhibitionVisitService extends ServiceImpl<MarketingExhibitionVisitRecordMapper, MarketingExhibitionVisitRecord>
        implements IFileObjService {

    private static final int MAX_SCENE_PHOTO_COUNT = 6;
    private static final String CONTACT_TYPE_MODULE_NAME = "MarketingExhibitionVisitContact";
    /**
     * 跟进记录主题：展会拜访来源标识。
     */
    private static final String CONTACT_RECORD_THEME = "展会拜访";
    /**
     * 跟进方式字典名称：面谈跟进。
     */
    private static final String FACE_TO_FACE_FOLLOW_UP_NAME = "面谈跟进";
    /**
     * 字典启用状态：0 启用。
     */
    private static final String DICT_STATUS_ENABLED = "0";
    /**
     * 联系方向：2 出。
     */
    private static final Integer CONTACT_DIRECTION_OUT = 2;
    /**
     * BP 跟进记录业务伙伴类型：0 供货商、1 承运商、2 服务商。
     */
    private static final Integer BP_OBJ_TYPE_SUPPLIER = 0;
    private static final Integer BP_OBJ_TYPE_CARRIER = 1;
    private static final Integer BP_OBJ_TYPE_DEALINGS = 2;

    @Resource
    private MarketingExhibitionPlanMapper planMapper;

    @Resource
    private MarketingExhibitionVisitContactService contactService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private ContactTypeFiledValueService contactTypeFiledValueService;

    @Resource
    private SysContactService sysContactService;

    @Resource
    private SysAuxiliaryService sysAuxiliaryService;

    @Resource
    private CrmOpenPoolService crmOpenPoolService;

    @Resource
    private CrmContactRecordService crmContactRecordService;

    @Resource
    private BpContactRecordService bpContactRecordService;

    @Resource
    private SysDictTypeService sysDictTypeService;

    /**
     * 拜访记录列表统一走 Mapper SQL，便于 DataScope 插件拼接全局数据权限。
     *
     * @param reqVo 查询条件
     * @return 拜访记录分页结果
     */
    public Page<MarketingExhibitionVisitPageRespVo> pageQuery(MarketingExhibitionVisitPageReqVo reqVo) {
        MarketingExhibitionVisitPageReqVo pageReqVo = Objects.isNull(reqVo) ? new MarketingExhibitionVisitPageReqVo() : reqVo;
        SecurityUserInfo user = SecurityUtil.getUser();
        pageReqVo.setTenantId(user.getTenantId());
        pageReqVo.setOrgId(user.getOrgId());
        pageReqVo.setUserId(user.getUserId());
        Page<MarketingExhibitionVisitPageRespVo> page = baseMapper.findPage(
                new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize()), pageReqVo);
        fillContactSnapshots(page.getRecords());
        fillArchiveSnapshots(page.getRecords(), user);
        return page;
    }

    /**
     * 联系人漏斗
     *
     * @param reqVo 查询条件
     * @return #{@link UserIdName}
     */
    public Page<UserIdName> contactFunnel(MarketingExhibitionVisitPageReqVo reqVo) {
        MarketingExhibitionVisitPageReqVo pageReqVo = Objects.isNull(reqVo) ? new MarketingExhibitionVisitPageReqVo() : reqVo;
        SecurityUserInfo user = SecurityUtil.getUser();
        pageReqVo.setTenantId(user.getTenantId());
        pageReqVo.setOrgId(user.getOrgId());
        pageReqVo.setUserId(user.getUserId());
        return baseMapper.contactFunnel(new Page<>(pageReqVo.getPageNum(), pageReqVo.getPageSize()), pageReqVo);
    }

    /**
     * 查询拜访记录详情，并回填联系人和附件。
     *
     * @param reqVo 详情入参
     * @return 拜访记录详情
     */
    public MarketingExhibitionVisitDetailRespVo detail(MarketingExhibitionVisitDetailReqVo reqVo) {
        MarketingExhibitionVisitRecord record = requireVisit(reqVo);
        MarketingExhibitionVisitDetailRespVo respVo = BeanUtil.copyProperties(toPageResp(record), MarketingExhibitionVisitDetailRespVo.class);
        fillArchiveSnapshot(respVo, record.getCompanyName(), record.getCompanyType(), SecurityUtil.getUser());
        fillPlanSnapshot(respVo, record);
        respVo.setCompanyWebsite(record.getCompanyWebsite());
        respVo.setCompanyAddress(record.getCompanyAddress());
        respVo.setFollowType(record.getFollowType());
        respVo.setFollowContent(record.getFollowContent());
        respVo.setScenePhotoFileList(fileRelatedSearchService.getFullFileByObjIdAndObjType(
                record.getId(), FileObjTypeEnum.MARKETING_EXHIBITION_VISIT_SCENE_PHOTO.getObjType()));
        respVo.setContactList(listContacts(record.getId()));
        return respVo;
    }

    /**
     * 新增拜访记录。公司名称允许为空，保存前统一校验联系人和现场照片上限。
     *
     * @param reqVo 保存入参
     * @return 保存结果和候选档案
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionVisitSaveRespVo saveVisit(MarketingExhibitionVisitSaveReqVo reqVo) {
        validateSave(reqVo);
        MarketingExhibitionPlan plan = requirePlan(reqVo.getPlanId());
        Long visitId = IdWorker.getId();
        SecurityUserInfo user = SecurityUtil.getUser();
        MarketingExhibitionVisitRecord record = buildVisitRecord(reqVo, plan, user);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 切换用户时仍归属原始操作人，组织与权限继续使用当前业务上下文。
        record.setCreateBy(Objects.nonNull(simpleUser.getOriginalUserId()) ? simpleUser.getOriginalUserId() : simpleUser.getUserId());
        record.setCreateName(Objects.nonNull(simpleUser.getOriginalRealName()) ? simpleUser.getOriginalRealName() : simpleUser.getRealName());
        record.setId(visitId);
        record.setVersion(0);
        save(record);
        syncContacts(false, visitId, reqVo.getContactList(), user);
        syncVisitFiles(visitId, reqVo.getScenePhotoFileIds());
        // 2. 按公司名匹配四类档案一次，联系人补录与跟进记录同步共用候选，避免重复匹配（BP 档案表公司名无索引）
        List<MarketingExhibitionVisitArchiveCandidateRespVo> archiveCandidates = findVisitArchiveCandidates(record, user);
        syncMatchedArchiveContacts(record, reqVo.getContactList(), user, archiveCandidates);
        // 3. 静默同步跟进记录：内容为空跳过，内容有变化即同步并记录本次内容
        syncArchiveContactRecords(record, reqVo.getContactList(), user, archiveCandidates, record.getLastSyncContent());
        log.info("新增展会拜访记录成功, visitId={}, companyName={}", visitId, record.getCompanyName());
        return toSaveResp(record, user);
    }

    /**
     * 编辑拜访记录。移动端和 PC 共用该路径，避免两套校验规则漂移。
     *
     * @param reqVo 编辑入参
     * @return 保存结果和候选档案
     */
    @Transactional(rollbackFor = Exception.class)
    public MarketingExhibitionVisitSaveRespVo updateVisit(MarketingExhibitionVisitUpdateReqVo reqVo) {
        // 1. 参数与版本号基础校验
        if (Objects.isNull(reqVo)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_SAVE_PARAM_EMPTY);
        }
        if (Objects.isNull(reqVo.getId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_ID_EMPTY);
        }
        if (Objects.isNull(reqVo.getVersion())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_VERSION_EMPTY);
        }
        validateSave(reqVo);
        // 2. 加载原记录（含跟进记录同步状态）与参展计划
        MarketingExhibitionVisitRecord old = requireVisit(buildDetailReq(reqVo.getId()));
        MarketingExhibitionPlan plan = requirePlan(reqVo.getPlanId());
        SecurityUserInfo user = SecurityUtil.getUser();
        // 3. 乐观锁更新主表，并全量重建联系人、联系方式明细与附件关联
        MarketingExhibitionVisitRecord record = buildVisitRecord(reqVo, plan, user);
        // 更新 SQL 不写创建人；同步跟进记录也必须沿用原记录的创建人。
        record.setCreateBy(old.getCreateBy());
        record.setCreateName(old.getCreateName());
        record.setId(old.getId());
        record.setVersion(reqVo.getVersion() + 1);
        if (!updateVisitRecord(record, reqVo.getVersion(), user)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_VERSION_CONFLICT);
        }
        syncContacts(true, record.getId(), reqVo.getContactList(), user);
        syncVisitFiles(record.getId(), reqVo.getScenePhotoFileIds());
        // 4. 按公司名匹配四类档案一次，联系人补录与跟进记录补同步共用候选
        List<MarketingExhibitionVisitArchiveCandidateRespVo> archiveCandidates = findVisitArchiveCandidates(record, user);
        syncMatchedArchiveContacts(record, reqVo.getContactList(), user, archiveCandidates);
        // 5. 跟进内容同步以内容为幂等键：为空或未变化跳过，变化即再同步；公司名纠正后也可在此补同步
        syncArchiveContactRecords(record, reqVo.getContactList(), user, archiveCandidates, old.getLastSyncContent());
        log.info("编辑展会拜访记录成功, visitId={}, version={}, companyName={}",
                record.getId(), record.getVersion(), record.getCompanyName());
        return toSaveResp(record, user);
    }

    /**
     * 删除拜访记录，并同步删除联系人和文件关联。支持批量删除：入参 ids 优先，单条可兼容传入 id。
     * 批量加载后按租户、组织统一校验存在性，任一记录不存在或无权限则整体抛出异常（事务回滚）。
     *
     * @param reqVo 删除入参，包含拜访记录 ID 集合
     * @return 是否全部删除成功
     */
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteVisit(MarketingExhibitionVisitDeleteReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_ID_EMPTY);
        }
        // 1. 统一为 ID 集合：批量 ids 优先，单条兼容 id，剔除空值并去重
        List<Long> idList = CollUtil.isEmpty(reqVo.getIds())
                ? (Objects.isNull(reqVo.getId()) ? Collections.emptyList() : Collections.singletonList(reqVo.getId()))
                : reqVo.getIds();
        List<Long> validIds = idList.stream().filter(Objects::nonNull).distinct().toList();
        if (CollUtil.isEmpty(idList) || CollUtil.isEmpty(validIds)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_ID_EMPTY);
        }
        // 2. 一次性批量加载并按租户、组织校验存在性，数量不一致说明有记录不存在或无权限
        SecurityUserInfo user = SecurityUtil.getUser();
        List<MarketingExhibitionVisitRecord> records = list(new LambdaQueryWrapper<MarketingExhibitionVisitRecord>()
                .in(MarketingExhibitionVisitRecord::getId, validIds)
                .eq(MarketingExhibitionVisitRecord::getTenantId, user.getTenantId())
                .eq(MarketingExhibitionVisitRecord::getOrgId, user.getOrgId()));
        if (records.size() != validIds.size()) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_NOT_EXIST_OR_NO_PERMISSION);
        }
        // 3. 逐条清理联系人、联系方式明细与文件关联后，批量逻辑删除主表
        for (MarketingExhibitionVisitRecord record : records) {
            removeContactRelatedData(record.getId());
            contactService.remove(new LambdaQueryWrapper<MarketingExhibitionVisitContact>()
                    .eq(MarketingExhibitionVisitContact::getVisitId, record.getId()));
            syncVisitFiles(record.getId(), Collections.emptyList());
            removeLegacyVisitCardFiles(record.getId());
        }
        removeByIds(validIds);
        return Boolean.TRUE;
    }

    /**
     * 文件中心按业务 ID 反查拜访记录编号。
     *
     * @param ids 业务主键集合
     * @return 文件业务编号
     */
    @Override
    public Set<FileTypeModel> getObjCode(List<Long> ids) {
        Set<FileTypeModel> codes = new HashSet<>();
        if (CollUtil.isEmpty(ids)) {
            return codes;
        }
        List<MarketingExhibitionVisitRecord> records = list(new LambdaQueryWrapper<MarketingExhibitionVisitRecord>()
                .in(MarketingExhibitionVisitRecord::getId, ids));
        for (MarketingExhibitionVisitRecord record : records) {
            FileTypeModel model = new FileTypeModel();
            model.setObjId(record.getId());
            // 拜访记录没有业务编号，附件对象编码使用业务主键。
            model.setCode(String.valueOf(record.getId()));
            codes.add(model);
        }
        List<MarketingExhibitionVisitContact> contacts = contactService.list(new LambdaQueryWrapper<MarketingExhibitionVisitContact>()
                .in(MarketingExhibitionVisitContact::getId, ids));
        for (MarketingExhibitionVisitContact contact : contacts) {
            FileTypeModel model = new FileTypeModel();
            model.setObjId(contact.getId());
            model.setCode(contact.getVisitId() + "-" + contact.getContactName());
            codes.add(model);
        }
        return codes;
    }

    private MarketingExhibitionVisitRecord buildVisitRecord(MarketingExhibitionVisitSaveReqVo reqVo,
                                                            MarketingExhibitionPlan plan,
                                                            SecurityUserInfo user) {
        MarketingExhibitionVisitRecord record = BeanUtil.copyProperties(reqVo, MarketingExhibitionVisitRecord.class);
        record.setExhibitionId(plan.getExhibitionId());
        record.setExhibitionSessionId(plan.getExhibitionSessionId());
        record.setOrgId(user.getOrgId());
        record.setPhotoCount(CollUtil.size(reqVo.getScenePhotoFileIds()));
        return record;
    }

    private boolean updateVisitRecord(MarketingExhibitionVisitRecord record, Integer version, SecurityUserInfo user) {
        LambdaUpdateWrapper<MarketingExhibitionVisitRecord> wrapper = new LambdaUpdateWrapper<MarketingExhibitionVisitRecord>()
                .eq(MarketingExhibitionVisitRecord::getId, record.getId())
                .eq(MarketingExhibitionVisitRecord::getTenantId, user.getTenantId())
                .eq(MarketingExhibitionVisitRecord::getOrgId, user.getOrgId())
                .eq(MarketingExhibitionVisitRecord::getVersion, version)
                .set(MarketingExhibitionVisitRecord::getPlanId, record.getPlanId())
                .set(MarketingExhibitionVisitRecord::getExhibitionId, record.getExhibitionId())
                .set(MarketingExhibitionVisitRecord::getExhibitionSessionId, record.getExhibitionSessionId())
                .set(MarketingExhibitionVisitRecord::getVisitTime, record.getVisitTime())
                .set(MarketingExhibitionVisitRecord::getCompanyName, record.getCompanyName())
                .set(MarketingExhibitionVisitRecord::getCompanyType, record.getCompanyType())
                .set(MarketingExhibitionVisitRecord::getCompanyWebsite, record.getCompanyWebsite())
                .set(MarketingExhibitionVisitRecord::getCompanyAddress, record.getCompanyAddress())
                .set(MarketingExhibitionVisitRecord::getFollowType, record.getFollowType())
                .set(MarketingExhibitionVisitRecord::getFollowContent, record.getFollowContent())
                .set(MarketingExhibitionVisitRecord::getPhotoCount, record.getPhotoCount())
                .set(MarketingExhibitionVisitRecord::getVersion, record.getVersion())
                .set(MarketingExhibitionVisitRecord::getUpdateBy, user.getUserId())
                .set(MarketingExhibitionVisitRecord::getUpdateTime, new Date());
        return update(wrapper);
    }

    private void syncContacts(Boolean isRemove, Long visitId, List<MarketingExhibitionVisitContactReqVo> contactList, SecurityUserInfo user) {
        if (isRemove) {
            removeContactRelatedData(visitId);
            contactService.remove(new LambdaQueryWrapper<MarketingExhibitionVisitContact>()
                    .eq(MarketingExhibitionVisitContact::getVisitId, visitId));
        }
        List<MarketingExhibitionVisitContact> contacts = new ArrayList<>();
        for (MarketingExhibitionVisitContactReqVo item : contactList) {
            MarketingExhibitionVisitContact contact = BeanUtil.copyProperties(item, MarketingExhibitionVisitContact.class);
            contact.setId(IdWorker.getId());
            contact.setVisitId(visitId);
            contact.setOrgId(user.getOrgId());
            contact.setPrimaryFlag(Objects.isNull(contact.getPrimaryFlag()) ? 0 : contact.getPrimaryFlag());
            contact.setSort(Objects.isNull(contact.getSort()) ? 0 : contact.getSort());
            contacts.add(contact);
        }
        if (CollUtil.isNotEmpty(contacts)) {
            contacts.get(0).setPrimaryFlag(1);
        }
        contactService.saveBatch(contacts);
        for (int i = 0; i < contacts.size(); i++) {
            Long cardFileId = contactList.get(i).getCardFileId();
            syncFileGroup(contacts.get(i).getId(),
                    Objects.isNull(cardFileId) ? Collections.emptyList() : Collections.singletonList(cardFileId),
                    FileObjTypeEnum.MARKETING_EXHIBITION_VISIT_CARD);
        }
        syncContactTypeValues(contacts, contactList, user);
        removeLegacyVisitCardFiles(visitId);
    }

    /**
     * 按公司名等值匹配四类档案候选。
     * BP 三张档案表的公司名列无索引，匹配代价较高，单次保存内只查询一次，
     * 由联系人补录与跟进记录同步共用，避免重复执行档案匹配。
     *
     * @param record 拜访记录
     * @param user   当前登录人
     * @return 四类档案匹配候选列表，公司名为空时返回空集合
     */
    private List<MarketingExhibitionVisitArchiveCandidateRespVo> findVisitArchiveCandidates(
            MarketingExhibitionVisitRecord record, SecurityUserInfo user) {
        if (Objects.isNull(record) || CharSequenceUtil.isBlank(record.getCompanyName())) {
            return Collections.emptyList();
        }
        return baseMapper.findArchiveCandidates(
                CharSequenceUtil.trim(record.getCompanyName()), user.getTenantId(), user.getOrgId(), null);
    }

    /**
     * 将拜访联系人补充到已匹配的四类档案中。
     * 已存在相同姓名和联系电话的联系人不重复写入，避免编辑拜访记录时反复新增。
     * 档案候选由调用方查询一次传入，同一保存内不重复匹配档案。
     */
    private void syncMatchedArchiveContacts(MarketingExhibitionVisitRecord record,
                                            List<MarketingExhibitionVisitContactReqVo> visitContacts,
                                            SecurityUserInfo user,
                                            List<MarketingExhibitionVisitArchiveCandidateRespVo> candidates) {
        if (Objects.isNull(record) || CharSequenceUtil.isBlank(record.getCompanyName()) || CollUtil.isEmpty(visitContacts)) {
            return;
        }
        if (CollUtil.isEmpty(candidates)) {
            return;
        }
        Map<String, MAuxiliary> contactAuxMap = sysAuxiliaryService.getContactAuxMap();
        Set<String> archiveKeys = new HashSet<>();
        for (MarketingExhibitionVisitArchiveCandidateRespVo candidate : candidates) {
            if (Objects.isNull(candidate) || Objects.isNull(candidate.getArchiveId())) {
                continue;
            }
            String moduleName = getArchiveModuleName(candidate.getArchiveType());
            if (CharSequenceUtil.isBlank(moduleName)
                    || !archiveKeys.add(candidate.getArchiveType() + ":" + candidate.getArchiveId())) {
                continue;
            }
            syncArchiveContacts(candidate.getArchiveId(), moduleName, visitContacts, user, contactAuxMap);
        }
    }

    private void syncArchiveContacts(Long archiveId, String moduleName,
                                     List<MarketingExhibitionVisitContactReqVo> visitContacts,
                                     SecurityUserInfo user, Map<String, MAuxiliary> contactAuxMap) {
        List<SysContact> archiveContacts = sysContactService.list(new LambdaQueryWrapper<SysContact>()
                .eq(SysContact::getModuleId, archiveId)
                .eq(SysContact::getModuleName, moduleName)
                .eq(SysContact::getTenantId, user.getTenantId())
                .eq(SysContact::getOrgId, user.getOrgId())
                .eq(SysContact::getDeleteFlag, 0));
        Map<String, Set<String>> contactPhoneMap = buildArchiveContactPhoneMap(archiveContacts);
        List<SysContactVo> additions = new ArrayList<>();
        for (MarketingExhibitionVisitContactReqVo visitContact : visitContacts) {
            if (Objects.isNull(visitContact) || CharSequenceUtil.isBlank(visitContact.getContactName())) {
                continue;
            }
            String contactName = normalizeContactName(visitContact.getContactName());
            Set<String> incomingPhones = getContactPhoneValues(visitContact);
            Set<String> archivePhones = contactPhoneMap.get(contactName);
            if (isDuplicateArchiveContact(archivePhones, incomingPhones)) {
                continue;
            }
            additions.add(buildArchiveContact(visitContact, moduleName, user, contactAuxMap));
            contactPhoneMap.computeIfAbsent(contactName, key -> new HashSet<>()).addAll(incomingPhones);
        }
        if (CollUtil.isNotEmpty(additions)) {
            sysContactService.saveAll(archiveId, additions);
        }
    }

    private Map<String, Set<String>> buildArchiveContactPhoneMap(List<SysContact> archiveContacts) {
        if (CollUtil.isEmpty(archiveContacts)) {
            return new HashMap<>();
        }
        List<Long> contactIds = archiveContacts.stream()
                .map(SysContact::getContactId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, Set<String>> phoneMapByContactId = new HashMap<>();
        if (CollUtil.isNotEmpty(contactIds)) {
            for (ContactTypeFiledValue item : contactTypeFiledValueService.getBaseMapper().selectListByContactIds(contactIds)) {
                if (Objects.isNull(item) || !ContactTypeCodeConstants.PHONE_TYPE.contains(item.getContactTypeCode())) {
                    continue;
                }
                String phone = normalizePhone(item.getCleanValue());
                if (CharSequenceUtil.isBlank(phone)) {
                    phone = normalizePhone(item.getValue());
                }
                if (CharSequenceUtil.isNotBlank(phone)) {
                    phoneMapByContactId.computeIfAbsent(item.getContactId(), key -> new HashSet<>()).add(phone);
                }
            }
        }
        Map<String, Set<String>> contactPhoneMap = new HashMap<>();
        for (SysContact archiveContact : archiveContacts) {
            String contactName = normalizeContactName(archiveContact.getContactName());
            if (CharSequenceUtil.isBlank(contactName)) {
                continue;
            }
            contactPhoneMap.computeIfAbsent(contactName, key -> new HashSet<>())
                    .addAll(phoneMapByContactId.getOrDefault(archiveContact.getContactId(), Collections.emptySet()));
        }
        return contactPhoneMap;
    }

    private boolean isDuplicateArchiveContact(Set<String> archivePhones, Set<String> incomingPhones) {
        if (Objects.isNull(archivePhones)) {
            return false;
        }
        if (CollUtil.isEmpty(incomingPhones)) {
            return true;
        }
        return incomingPhones.stream().anyMatch(archivePhones::contains);
    }

    private SysContactVo buildArchiveContact(MarketingExhibitionVisitContactReqVo visitContact, String moduleName,
                                             SecurityUserInfo user, Map<String, MAuxiliary> contactAuxMap) {
        SysContactVo contact = new SysContactVo();
        contact.setModuleName(moduleName);
        contact.setContactName(CharSequenceUtil.trim(visitContact.getContactName()));
        contact.setSex(visitContact.getGender());
        contact.setDuty(visitContact.getPositionName());
        contact.setCommonMail(visitContact.getEmail());
        contact.setBirthDate(visitContact.getBirthDate());
        contact.setCalendarType(parseCalendarType(visitContact.getCalendarType()));
        contact.setIsDefault(DefaultStatusEnum.NOT_DEFAULT.getKey());
        contact.setContactTypeList(buildArchiveContactTypeList(visitContact, moduleName, user, contactAuxMap));
        return contact;
    }

    private List<ContactTypeFiledValue> buildArchiveContactTypeList(MarketingExhibitionVisitContactReqVo visitContact,
                                                                     String moduleName, SecurityUserInfo user,
                                                                     Map<String, MAuxiliary> contactAuxMap) {
        List<ContactTypeFiledValue> contactTypeList = new ArrayList<>();
        if (CollUtil.isNotEmpty(visitContact.getContactTypeList())) {
            for (ContactTypeFiledValue source : visitContact.getContactTypeList()) {
                if (Objects.isNull(source)) {
                    continue;
                }
                addArchiveContactType(contactTypeList, source.getContactTypeCode(), source.getValue(),
                        moduleName, user, contactAuxMap);
            }
        }
        addArchiveContactType(contactTypeList, ContactTypeCodeConstants.PHONE, visitContact.getMobile(),
                moduleName, user, contactAuxMap);
        addArchiveContactType(contactTypeList, ContactTypeCodeConstants.LANDLINE_PHONE, visitContact.getTelephone(),
                moduleName, user, contactAuxMap);
        addArchiveContactType(contactTypeList, ContactTypeCodeConstants.WORK_PHONE, visitContact.getWorkPhone(),
                moduleName, user, contactAuxMap);
        return contactTypeList;
    }

    private void addArchiveContactType(List<ContactTypeFiledValue> contactTypeList, String contactTypeCode, String value,
                                       String moduleName, SecurityUserInfo user, Map<String, MAuxiliary> contactAuxMap) {
        if (CharSequenceUtil.isBlank(contactTypeCode) || CharSequenceUtil.isBlank(value)) {
            return;
        }
        String normalizedValue = CharSequenceUtil.trim(value);
        if (contactTypeList.stream().anyMatch(item -> CharSequenceUtil.equals(item.getContactTypeCode(), contactTypeCode)
                && CharSequenceUtil.equals(normalizeContactTypeValue(contactTypeCode, item.getValue()),
                normalizeContactTypeValue(contactTypeCode, normalizedValue)))) {
            return;
        }
        MAuxiliary auxiliary = contactAuxMap.get(contactTypeCode);
        if (Objects.isNull(auxiliary)) {
            return;
        }
        ContactTypeFiledValue contactType = new ContactTypeFiledValue();
        contactType.setModuleName(moduleName);
        contactType.setAuxId(auxiliary.getId());
        contactType.setAuxName(auxiliary.getCnName());
        contactType.setContactTypeCode(contactTypeCode);
        contactType.setValue(normalizedValue);
        contactType.setOrgId(user.getOrgId());
        contactType.setTenantId(user.getTenantId());
        if (ContactTypeCodeConstants.PHONE_TYPE.contains(contactTypeCode)) {
            contactType.setCleanValue(normalizePhone(normalizedValue));
        }
        contactTypeList.add(contactType);
    }

    private Set<String> getContactPhoneValues(MarketingExhibitionVisitContactReqVo visitContact) {
        Set<String> phones = new HashSet<>();
        addPhone(phones, visitContact.getMobile());
        addPhone(phones, visitContact.getTelephone());
        addPhone(phones, visitContact.getWorkPhone());
        if (CollUtil.isNotEmpty(visitContact.getContactTypeList())) {
            for (ContactTypeFiledValue item : visitContact.getContactTypeList()) {
                if (Objects.nonNull(item) && ContactTypeCodeConstants.PHONE_TYPE.contains(item.getContactTypeCode())) {
                    addPhone(phones, item.getValue());
                }
            }
        }
        return phones;
    }

    private void addPhone(Set<String> phones, String value) {
        String phone = normalizePhone(value);
        if (CharSequenceUtil.isNotBlank(phone)) {
            phones.add(phone);
        }
    }

    private String normalizeContactTypeValue(String contactTypeCode, String value) {
        return ContactTypeCodeConstants.PHONE_TYPE.contains(contactTypeCode) ? normalizePhone(value) : CharSequenceUtil.trim(value);
    }

    private String normalizePhone(String value) {
        return CharSequenceUtil.isBlank(value) ? null : SysContactService.cleanContactPhone(value);
    }

    private String normalizeContactName(String contactName) {
        return CharSequenceUtil.trim(contactName);
    }

    private Integer parseCalendarType(String calendarType) {
        if (CharSequenceUtil.isBlank(calendarType)) {
            return null;
        }
        try {
            return Integer.valueOf(calendarType);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private String getArchiveModuleName(Integer archiveType) {
        if (Objects.equals(archiveType, BizSourceBillTypeEnum.CUSTOMER.getValue())) {
            return ModuleConstants.CUSTOMER;
        }
        if (Objects.equals(archiveType, BizSourceBillTypeEnum.SUPPLIER.getValue())) {
            return ModuleConstants.SUPPLIER;
        }
        if (Objects.equals(archiveType, BizSourceBillTypeEnum.CARRIER.getValue())) {
            return ModuleConstants.CARRIER;
        }
        if (Objects.equals(archiveType, BizSourceBillTypeEnum.CORRESPONDENT.getValue())) {
            return ModuleConstants.DEALING_COMPANY;
        }
        return null;
    }

    private void syncVisitFiles(Long visitId, List<Long> scenePhotoFileIds) {
        syncFileGroup(visitId, scenePhotoFileIds, FileObjTypeEnum.MARKETING_EXHIBITION_VISIT_SCENE_PHOTO);
    }

    private void removeContactRelatedData(Long visitId) {
        List<Long> contactIds = listContactIds(visitId);
        if (CollUtil.isEmpty(contactIds)) {
            return;
        }
        deleteFileGroup(contactIds, FileObjTypeEnum.MARKETING_EXHIBITION_VISIT_CARD);
        contactTypeFiledValueService.deleteBatchByContactIds(contactIds);
    }

    /**
     * 保存拜访联系人的联系方式明细。
     * auxId 优先取前端选择值（联系方式类型下拉选中项主键，与辅助档案一致）；
     * OCR 名片识别等自动填充场景不携带 auxId，此时按 contactTypeCode 从辅助档案兜底回填
     * （注意部分类型如"展会拜访"code 为空，无法兜底）；两者皆缺视为未选择类型，抛出业务异常提示补全。
     */
    private void syncContactTypeValues(List<MarketingExhibitionVisitContact> contacts,
                                       List<MarketingExhibitionVisitContactReqVo> contactList,
                                       SecurityUserInfo user) {
        if (CollUtil.isEmpty(contacts)) {
            return;
        }
        Map<String, MAuxiliary> contactAuxMap = null;
        List<ContactTypeFiledValue> contactTypeValues = new ArrayList<>();
        for (int i = 0; i < contacts.size(); i++) {
            List<ContactTypeFiledValue> contactTypeList = contactList.get(i).getContactTypeList();
            if (CollUtil.isEmpty(contactTypeList)) {
                continue;
            }
            MarketingExhibitionVisitContact contact = contacts.get(i);
            for (ContactTypeFiledValue item : contactTypeList) {
                if (Objects.isNull(item)) {
                    continue;
                }
                Long auxId = item.getAuxId();
                String auxName = item.getAuxName();
                if (Objects.isNull(auxId)) {
                    if (Objects.isNull(contactAuxMap)) {
                        contactAuxMap = sysAuxiliaryService.getContactAuxMap();
                    }
                    MAuxiliary auxiliary = CharSequenceUtil.isBlank(item.getContactTypeCode())
                            ? null : contactAuxMap.get(item.getContactTypeCode().trim());
                    if (Objects.isNull(auxiliary)) {
                        throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_CONTACT_TYPE_EMPTY);
                    }
                    auxId = auxiliary.getId();
                    auxName = auxiliary.getCnName();
                }
                ContactTypeFiledValue value = BeanUtil.copyProperties(item, ContactTypeFiledValue.class);
                value.setId(IdWorker.getId());
                value.setContactId(contact.getId());
                value.setModuleName(CONTACT_TYPE_MODULE_NAME);
                value.setAuxId(auxId);
                value.setAuxName(auxName);
                value.setOrgId(user.getOrgId());
                value.setTenantId(user.getTenantId());
                if (ContactTypeCodeConstants.PHONE_TYPE.contains(value.getContactTypeCode())) {
                    value.setCleanValue(SysContactService.cleanContactPhone(value.getValue()));
                }
                contactTypeValues.add(value);
            }
        }
        if (CollUtil.isNotEmpty(contactTypeValues)) {
            contactTypeFiledValueService.saveAll(contactTypeValues);
        }
    }

    private void removeLegacyVisitCardFiles(Long visitId) {
        deleteFileGroup(Collections.singletonList(visitId), FileObjTypeEnum.MARKETING_EXHIBITION_VISIT_CARD);
    }

    private void deleteFileGroup(List<Long> objIds, FileObjTypeEnum objTypeEnum) {
        if (CollUtil.isEmpty(objIds)) {
            return;
        }
        List<Long> oldRelatedIds = fileRelatedSearchService.listRelatedIdsByObjIdsAndObjType(objIds, objTypeEnum.getObjType());
        if (CollUtil.isEmpty(oldRelatedIds)) {
            return;
        }
        BizFileReq fileReq = new BizFileReq()
                .withObjType(objTypeEnum.getObjType())
                .withDeleteRelatedIdList(oldRelatedIds)
                .withAddFileIdList(Collections.emptyList());
        if (!sysFileService.updateFileRelated(fileReq)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_FILE_SAVE_FAIL);
        }
    }

    private void syncFileGroup(Long visitId, List<Long> fileIds, FileObjTypeEnum objTypeEnum) {
        List<Long> normalizedFileIds = normalizeIds(fileIds);
        List<Long> oldRelatedIds = fileRelatedSearchService.listRelatedIdsByObjIdsAndObjType(
                Collections.singletonList(visitId), objTypeEnum.getObjType());
        BizFileReq fileReq = new BizFileReq()
                .withObjId(visitId)
                .withObjType(objTypeEnum.getObjType())
                .withDeleteRelatedIdList(oldRelatedIds)
                .withAddFileIdList(normalizedFileIds);
        if (!sysFileService.updateFileRelated(fileReq)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_FILE_SAVE_FAIL);
        }
    }


    private void validateSave(MarketingExhibitionVisitSaveReqVo reqVo) {
        if (Objects.isNull(reqVo)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_SAVE_PARAM_EMPTY);
        }
        if (Objects.isNull(reqVo.getPlanId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_PLAN_EMPTY);
        }
        if (Objects.isNull(reqVo.getVisitTime())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_TIME_EMPTY);
        }
        if (CollUtil.size(reqVo.getScenePhotoFileIds()) > MAX_SCENE_PHOTO_COUNT) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_SCENE_PHOTO_LIMIT, MAX_SCENE_PHOTO_COUNT);
        }
        if (CollUtil.isEmpty(reqVo.getContactList())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_CONTACT_EMPTY);
        }
        for (MarketingExhibitionVisitContactReqVo contact : reqVo.getContactList()) {
            if (Objects.isNull(contact) || CharSequenceUtil.isBlank(contact.getContactName())) {
                throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_CONTACT_NAME_EMPTY);
            }
        }
    }

    private MarketingExhibitionVisitRecord requireVisit(MarketingExhibitionVisitDetailReqVo reqVo) {
        if (Objects.isNull(reqVo) || Objects.isNull(reqVo.getId())) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_ID_EMPTY);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setTenantId(user.getTenantId());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setUserId(user.getUserId());
        MarketingExhibitionVisitRecord record = baseMapper.findById(reqVo);
        if (Objects.isNull(record)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_VISIT_NOT_EXIST_OR_NO_PERMISSION);
        }
        return record;
    }

    private MarketingExhibitionPlan requirePlan(Long planId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        MarketingExhibitionPlan plan = planMapper.selectOne(new LambdaQueryWrapper<MarketingExhibitionPlan>()
                .eq(MarketingExhibitionPlan::getId, planId)
                .eq(MarketingExhibitionPlan::getTenantId, user.getTenantId())
                .eq(MarketingExhibitionPlan::getOrgId, user.getOrgId()));
        if (Objects.isNull(plan)) {
            throw new ServiceException(EdmErrorCode.MARKETING_EXHIBITION_PLAN_NOT_EXIST_OR_NO_PERMISSION);
        }
        return plan;
    }

    private List<MarketingExhibitionVisitContactRespVo> listContacts(Long visitId) {
        List<MarketingExhibitionVisitContact> contacts = contactService.list(new LambdaQueryWrapper<MarketingExhibitionVisitContact>()
                .eq(MarketingExhibitionVisitContact::getVisitId, visitId)
                .orderByAsc(MarketingExhibitionVisitContact::getSort));
        if (CollUtil.isEmpty(contacts)) {
            return Collections.emptyList();
        }
        List<Long> contactIds = contacts.stream().map(MarketingExhibitionVisitContact::getId).toList();
        Map<Long, List<BizFileResp>> contactCardFileMap = fileRelatedSearchService.getFullFileMapByObjId(
                contactIds, FileObjTypeEnum.MARKETING_EXHIBITION_VISIT_CARD.getObjType());
        Map<Long, List<ContactTypeFiledValue>> contactTypeValueMap = contactTypeFiledValueService.getBaseMapper()
                .selectListByContactIds(contactIds)
                .stream()
                .collect(Collectors.groupingBy(ContactTypeFiledValue::getContactId));
        return contacts
                .stream()
                .map(item -> {
                    MarketingExhibitionVisitContactRespVo respVo = BeanUtil.copyProperties(item, MarketingExhibitionVisitContactRespVo.class);
                    respVo.setContactTypeList(contactTypeValueMap.getOrDefault(item.getId(), CollUtil.newArrayList()));
                    List<BizFileResp> cardFiles = contactCardFileMap.get(item.getId());
                    if (CollUtil.isNotEmpty(cardFiles)) {
                        BizFileResp cardFile = cardFiles.get(0);
                        respVo.setCardFile(cardFile);
                    }
                    return respVo;
                })
                .toList();
    }

    private List<Long> listContactIds(Long visitId) {
        return contactService.list(new LambdaQueryWrapper<MarketingExhibitionVisitContact>()
                        .select(MarketingExhibitionVisitContact::getId)
                        .eq(MarketingExhibitionVisitContact::getVisitId, visitId))
                .stream()
                .map(MarketingExhibitionVisitContact::getId)
                .filter(Objects::nonNull)
                .toList();
    }

    private MarketingExhibitionVisitPageRespVo toPageResp(MarketingExhibitionVisitRecord record) {
        MarketingExhibitionVisitPageRespVo respVo = BeanUtil.copyProperties(record, MarketingExhibitionVisitPageRespVo.class);
        MarketingExhibitionVisitContact firstContact = contactService.getOne(new LambdaQueryWrapper<MarketingExhibitionVisitContact>()
                .eq(MarketingExhibitionVisitContact::getVisitId, record.getId())
                .orderByAsc(MarketingExhibitionVisitContact::getSort)
                .last("limit 1"), false);
        if (Objects.nonNull(firstContact)) {
            respVo.setContactName(firstContact.getContactName());
            respVo.setContactPhone(CharSequenceUtil.isNotBlank(firstContact.getMobile()) ? firstContact.getMobile() : firstContact.getTelephone());
        }
        return respVo;
    }

    private void fillPlanSnapshot(MarketingExhibitionVisitPageRespVo respVo, MarketingExhibitionVisitRecord record) {
        MarketingExhibitionPlan plan = planMapper.selectById(record.getPlanId());
        if (Objects.nonNull(plan)
                && Objects.equals(plan.getTenantId(), record.getTenantId())
                && Objects.equals(plan.getOrgId(), record.getOrgId())) {
            respVo.setPlanName(plan.getPlanName());
        }
    }

    /**
     * 详情页回填「建档」快照：按拜访单公司类型过滤候选，与列表建档列口径一致
     * （同步仍为跨类型全量写入，建档状态仅按所选类型判断）。
     * 唯一命中时回填档案类型/ID/名称；类型为空的历史数据经 mapper 空值守卫退化为全量匹配。
     */
    private void fillArchiveSnapshot(MarketingExhibitionVisitPageRespVo respVo, String companyName,
                                     Integer companyType, SecurityUserInfo user) {
        if (CharSequenceUtil.isBlank(companyName)) {
            respVo.setArchiveStatus(0);
            return;
        }
        List<MarketingExhibitionVisitArchiveCandidateRespVo> candidates = baseMapper.findArchiveCandidates(
                CharSequenceUtil.trim(companyName), user.getTenantId(), user.getOrgId(), companyType);
        respVo.setArchiveStatus(CollUtil.isEmpty(candidates) ? 0 : 1);
        if (CollUtil.size(candidates) == 1) {
            MarketingExhibitionVisitArchiveCandidateRespVo candidate = candidates.get(0);
            respVo.setArchiveType(candidate.getArchiveType());
            respVo.setArchiveId(candidate.getArchiveId());
            respVo.setArchiveName(candidate.getArchiveName());
        }
    }

    private void fillArchiveSnapshots(List<MarketingExhibitionVisitPageRespVo> records, SecurityUserInfo user) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        records.forEach(item -> item.setArchiveStatus(0));
        List<String> companyNames = records.stream()
                .map(MarketingExhibitionVisitPageRespVo::getCompanyName)
                .map(CharSequenceUtil::trim)
                .filter(CharSequenceUtil::isNotBlank)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(companyNames)) {
            return;
        }
        Map<String, List<MarketingExhibitionVisitArchiveCandidateRespVo>> candidateMap = baseMapper
                .findArchiveCandidatesByCompanyNames(companyNames, user.getTenantId(), user.getOrgId())
                .stream()
                .collect(Collectors.groupingBy(MarketingExhibitionVisitArchiveCandidateRespVo::getCompanyName));
        for (MarketingExhibitionVisitPageRespVo record : records) {
            String companyName = CharSequenceUtil.trim(record.getCompanyName());
            List<MarketingExhibitionVisitArchiveCandidateRespVo> candidates = candidateMap.get(companyName);
            if (CollUtil.isEmpty(candidates)) {
                continue;
            }
            Integer companyType = record.getCompanyType();
            List<MarketingExhibitionVisitArchiveCandidateRespVo> candidateRespVos = candidates.stream()
                    .filter(v -> v.getArchiveType().equals(companyType)).toList();
            if (CollUtil.isNotEmpty(candidateRespVos)) {
                MarketingExhibitionVisitArchiveCandidateRespVo candidate = candidateRespVos.get(0);
                record.setArchiveStatus(1);
                record.setArchiveType(candidate.getArchiveType());
                record.setArchiveId(candidate.getArchiveId());
                record.setArchiveName(candidate.getArchiveName());
                continue;
            }
        }
    }

    private void fillContactSnapshots(List<MarketingExhibitionVisitPageRespVo> records) {
        if (CollUtil.isEmpty(records)) {
            return;
        }
        List<Long> visitIds = records.stream()
                .map(MarketingExhibitionVisitPageRespVo::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (CollUtil.isEmpty(visitIds)) {
            return;
        }
        Map<Long, MarketingExhibitionVisitPageRespVo> contactMap = baseMapper.findContactSnapshotsByVisitIds(visitIds)
                .stream()
                .collect(Collectors.toMap(MarketingExhibitionVisitPageRespVo::getId, item -> item, (left, right) -> left));
        for (MarketingExhibitionVisitPageRespVo record : records) {
            MarketingExhibitionVisitPageRespVo contactSnapshot = contactMap.get(record.getId());
            if (Objects.isNull(contactSnapshot)) {
                continue;
            }
            record.setContactName(contactSnapshot.getContactName());
            record.setContactPhone(contactSnapshot.getContactPhone());
        }
    }

    private MarketingExhibitionVisitSaveRespVo toSaveResp(MarketingExhibitionVisitRecord record, SecurityUserInfo user) {
        MarketingExhibitionVisitSaveRespVo respVo = new MarketingExhibitionVisitSaveRespVo();
        respVo.setId(record.getId());
        respVo.setCandidateList(Collections.emptyList());
        fillOpenPoolCheckResult(respVo, record, user);
        return respVo;
    }

    private MarketingExhibitionVisitDetailReqVo buildDetailReq(Long id) {
        MarketingExhibitionVisitDetailReqVo detailReqVo = new MarketingExhibitionVisitDetailReqVo();
        detailReqVo.setId(id);
        return detailReqVo;
    }


    private List<Long> normalizeIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return ids.stream()
                .filter(Objects::nonNull)
//                .distinct()
                .toList();
    }


    /**
     * 根据名称查询档案候选，按档案类型升序返回。
     *
     * @param reqVo 公司名称关键字
     * @return 四类档案匹配候选列表
     */
    public List<MarketingExhibitionVisitArchiveCandidateRespVo> findArchiveByName(KeywordVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<MarketingExhibitionVisitArchiveCandidateRespVo> candidates =
                baseMapper.findArchiveCandidates(CharSequenceUtil.trim(reqVo.getKeyword()), user.getTenantId(), user.getOrgId(), null);
        return candidates.stream().sorted(Comparator.comparing(MarketingExhibitionVisitArchiveCandidateRespVo::getArchiveType)).toList();
    }

    /**
     * 保存/编辑成功后检查公司名是否命中公海客户，结果随保存返参下发，供前端弹窗领取（前端不再单独调用检查接口）。
     * 仅公司类型为客户(58)时检查：按公司名等值匹配客户档案（组织内客户名唯一，最多一条），
     * 命中后复用公海服务判定是否在公海池。租户、组织取当前登录人。
     *
     * @param respVo 保存返参
     * @param record 已保存的拜访记录
     * @param user   当前登录人
     */
    private void fillOpenPoolCheckResult(MarketingExhibitionVisitSaveRespVo respVo,
                                         MarketingExhibitionVisitRecord record,
                                         SecurityUserInfo user) {
        respVo.setNeedClaim(Boolean.FALSE);
        // 1. 前置校验：仅客户类型且公司名非空才检查
        if (Objects.isNull(record)
                || !Objects.equals(record.getCompanyType(), BizSourceBillTypeEnum.CUSTOMER.getValue())
                || CharSequenceUtil.isBlank(record.getCompanyName())) {
            return;
        }
        // 2. 按公司名等值匹配客户档案，未建档则无需领取
        List<MarketingExhibitionVisitArchiveCandidateRespVo> candidates = baseMapper.findArchiveCandidates(
                CharSequenceUtil.trim(record.getCompanyName()), user.getTenantId(), user.getOrgId(),
                BizSourceBillTypeEnum.CUSTOMER.getValue());
        if (CollUtil.isEmpty(candidates)) {
            return;
        }
        // 3. 复用公海服务判定：已建档且在公海池
        Long customerId = candidates.get(0).getArchiveId();
        respVo.setCustomerId(customerId);
        respVo.setNeedClaim(crmOpenPoolService.isCustomerBuiltAndInOpenPool(customerId));
    }

    /**
     * 拜访记录保存/编辑成功后，按已匹配的四类档案静默生成跟进记录（联系记录）。
     * 档案候选由调用方查询一次传入，同一保存内不重复匹配档案。
     * 幂等（以跟进内容为键）：跟进内容为空不同步；与最近一次已同步内容相同跳过；内容变化即再次同步一条。
     * 公司名未命中档案（含手打名称差字）时不记录同步内容，待后续编辑匹配成功后补同步。
     * 客户档案生成 crm_contact_record，供应商/承运商/服务商生成 bp_contact_record；
     * 记录人固定为拜访记录创建人；单个档案同步失败仅记录错误日志，不阻断拜访记录保存。
     *
     * @param record          拜访记录
     * @param visitContacts   拜访联系人入参
     * @param user            当前登录人
     * @param candidates      四类档案匹配候选
     * @param lastSyncContent 该拜访最近一次已同步的跟进内容，与本次内容相同时跳过
     */
    private void syncArchiveContactRecords(MarketingExhibitionVisitRecord record,
                                           List<MarketingExhibitionVisitContactReqVo> visitContacts,
                                           SecurityUserInfo user,
                                           List<MarketingExhibitionVisitArchiveCandidateRespVo> candidates,
                                           String lastSyncContent) {
        // 跟进内容为空不同步；与最近一次已同步内容一致时跳过，内容变化才再次同步
        if (Objects.isNull(record) || CharSequenceUtil.isBlank(record.getFollowContent())) {
            return;
        }
        // shortcut: 不回写既有跟进记录（缺少拜访记录 ID 关联），需要历史修复时先建立可靠关联。
        if (CharSequenceUtil.equals(record.getFollowContent(), lastSyncContent)) {
            return;
        }
        // 公司名未命中档案（含为空）时跳过，且不记录同步内容，留待编辑纠正公司名后补同步
        if (CharSequenceUtil.isBlank(record.getCompanyName()) || CollUtil.isEmpty(candidates)) {
            return;
        }
        MarketingExhibitionVisitContactReqVo firstContact = CollUtil.getFirst(visitContacts);
        MAuxiliary phoneType = null;
        if (Objects.nonNull(firstContact) && CharSequenceUtil.isNotBlank(firstContact.getMobile())) {
            try {
                phoneType = sysAuxiliaryService.getContactAuxMap().get(ContactTypeCodeConstants.PHONE);
            } catch (Exception e) {
                log.warn("读取拜访同步跟进记录的联系电话类型失败, visitId={}", record.getId(), e);
            }
        }
        SysDictData followUpMode = findFaceToFaceFollowUpMode();
        for (MarketingExhibitionVisitArchiveCandidateRespVo candidate : candidates) {
            if (Objects.isNull(candidate) || Objects.isNull(candidate.getArchiveType()) || Objects.isNull(candidate.getArchiveId())) {
                continue;
            }
            // 1. 客户档案走 CRM 跟进记录，其余三类走 BP 跟进记录
            // 2. 单档案同步失败不阻断保存：直接 save 实体（无独立事务代理边界），异常可安全捕获
            try {
                if (Objects.equals(candidate.getArchiveType(), BizSourceBillTypeEnum.CUSTOMER.getValue())) {
                    saveCrmContactRecord(candidate, record, firstContact, phoneType, user, followUpMode);
                } else {
                    saveBpContactRecord(candidate, record, firstContact, phoneType, user, followUpMode);
                }
            } catch (Exception e) {
                log.error("展会拜访记录同步跟进记录失败, visitId={}, archiveType={}, archiveId={}",
                        record.getId(), candidate.getArchiveType(), candidate.getArchiveId(), e);
            }
        }
        // 本次已匹配档案并尝试同步，记录本次同步内容：内容未变的后续保存不再重复生成（含部分档案同步失败场景，防重试重复）
        markLastSyncContent(record.getId(), record.getFollowContent());
    }

    /**
     * 记录拜访记录最近一次已同步的跟进内容。
     *
     * @param visitId       拜访记录ID
     * @param followContent 本次同步的跟进内容
     */
    private void markLastSyncContent(Long visitId, String followContent) {
        update(new LambdaUpdateWrapper<MarketingExhibitionVisitRecord>()
                .eq(MarketingExhibitionVisitRecord::getId, visitId)
                .set(MarketingExhibitionVisitRecord::getLastSyncContent, followContent));
    }

    /**
     * 为客户档案静默生成一条跟进记录（crm_contact_record）。
     * 字段映射：跟进方式=面谈跟进（字典），联系方向=出，内容=拜访跟进内容，起止时间=拜访时间。
     */
    private void saveCrmContactRecord(MarketingExhibitionVisitArchiveCandidateRespVo candidate,
                                      MarketingExhibitionVisitRecord record,
                                      MarketingExhibitionVisitContactReqVo firstContact,
                                      MAuxiliary phoneType,
                                      SecurityUserInfo user, SysDictData followUpMode) {
        CrmContactRecord contactRecord = new CrmContactRecord();
        contactRecord.setCustomerId(candidate.getArchiveId());
        contactRecord.setRecordTheme(CONTACT_RECORD_THEME);
        if (Objects.nonNull(firstContact)) {
            contactRecord.setContactId(findArchiveContactId(candidate.getArchiveId(), ModuleConstants.CUSTOMER,
                    firstContact.getContactName(), user));
            contactRecord.setContactName(CharSequenceUtil.trim(firstContact.getContactName()));
            contactRecord.setContactNum(firstContact.getMobile());
            if (Objects.nonNull(phoneType)) {
                contactRecord.setContactType(phoneType.getId());
                contactRecord.setContactTypeName(phoneType.getCnName());
            }
        }
        applyFollowUpMode(followUpMode, contactRecord::setFollowUpModeId, contactRecord::setFollowUpModeName);
        contactRecord.setIsInto(CONTACT_DIRECTION_OUT);
        contactRecord.setStartTime(record.getVisitTime());
        contactRecord.setEndTime(record.getVisitTime());
        contactRecord.setContent(record.getFollowContent());
        // 记录人沿用拜访记录创建人，编辑者与切换用户均不改变归属。
        contactRecord.setCreateBy(record.getCreateBy());
        contactRecord.setCreateName(record.getCreateName());
        crmContactRecordService.save(contactRecord);
    }

    /**
     * 为供应商/承运商/服务商档案静默生成一条跟进记录（bp_contact_record）。
     * objType 映射：0 供货商、1 承运商、2 服务商；其余字段映射与客户侧一致。
     */
    private void saveBpContactRecord(MarketingExhibitionVisitArchiveCandidateRespVo candidate,
                                     MarketingExhibitionVisitRecord record,
                                     MarketingExhibitionVisitContactReqVo firstContact,
                                     MAuxiliary phoneType,
                                     SecurityUserInfo user, SysDictData followUpMode) {
        BpContactRecord contactRecord = new BpContactRecord();
        contactRecord.setObjId(candidate.getArchiveId());
        contactRecord.setObjType(toBpObjType(candidate.getArchiveType()));
        contactRecord.setRecordTheme(CONTACT_RECORD_THEME);
        String moduleName = getArchiveModuleName(candidate.getArchiveType());
        if (Objects.nonNull(firstContact)) {
            contactRecord.setContactId(findArchiveContactId(candidate.getArchiveId(), moduleName,
                    firstContact.getContactName(), user));
            contactRecord.setContactName(CharSequenceUtil.trim(firstContact.getContactName()));
            contactRecord.setContactNum(firstContact.getMobile());
            if (Objects.nonNull(phoneType)) {
                contactRecord.setContactType(phoneType.getId());
                contactRecord.setContactTypeName(phoneType.getCnName());
            }
        }
        applyFollowUpMode(followUpMode, contactRecord::setFollowUpModeId, contactRecord::setFollowUpModeName);
        contactRecord.setIsInto(CONTACT_DIRECTION_OUT);
        contactRecord.setStartTime(record.getVisitTime());
        contactRecord.setEndTime(record.getVisitTime());
        contactRecord.setContent(record.getFollowContent());
        // 记录人沿用拜访记录创建人，编辑者与切换用户均不改变归属。
        contactRecord.setCreateBy(record.getCreateBy());
        contactRecord.setCreateName(record.getCreateName());
        contactRecord.setOrgId(user.getOrgId());
        bpContactRecordService.save(contactRecord);
    }

    /**
     * 档案类型转 BP 跟进记录业务伙伴类型：59供货商-0、60承运商-1、61服务商-2。
     *
     * @param archiveType 四类档案类型
     * @return BP 业务伙伴类型
     */
    private Integer toBpObjType(Integer archiveType) {
        if (Objects.equals(archiveType, BizSourceBillTypeEnum.SUPPLIER.getValue())) {
            return BP_OBJ_TYPE_SUPPLIER;
        }
        if (Objects.equals(archiveType, BizSourceBillTypeEnum.CARRIER.getValue())) {
            return BP_OBJ_TYPE_CARRIER;
        }
        return BP_OBJ_TYPE_DEALINGS;
    }

    /**
     * 在档案联系人中查找与拜访第一联系人同名的联系人ID，找不到返回 null。
     *
     * @param archiveId   档案ID
     * @param moduleName  档案联系人模块名
     * @param contactName 拜访联系人姓名
     * @param user        当前登录人
     * @return 档案联系人ID
     */
    private Long findArchiveContactId(Long archiveId, String moduleName, String contactName, SecurityUserInfo user) {
        if (CharSequenceUtil.isBlank(contactName) || CharSequenceUtil.isBlank(moduleName)) {
            return null;
        }
        SysContact contact = sysContactService.getOne(new LambdaQueryWrapper<SysContact>()
                .eq(SysContact::getModuleId, archiveId)
                .eq(SysContact::getModuleName, moduleName)
                .eq(SysContact::getContactName, CharSequenceUtil.trim(contactName))
                .eq(SysContact::getTenantId, user.getTenantId())
                .eq(SysContact::getOrgId, user.getOrgId())
                .eq(SysContact::getDeleteFlag, 0)
                .last("limit 1"), false);
        return Objects.isNull(contact) ? null : contact.getContactId();
    }

    /**
     * 查询租户字典中启用的"面谈跟进"跟进方式。
     * 未配置时返回 null，由调用方兜底：名称写"面谈跟进"、ID 置空，保证同步不失败。
     *
     * @return 字典项
     */
    private SysDictData findFaceToFaceFollowUpMode() {
        List<SysDictData> dictDataList = sysDictTypeService.getDictDatas(DictDataEnum.FOLLOW_UP_TYPE.getDictType());
        if (CollUtil.isEmpty(dictDataList)) {
            return null;
        }
        return dictDataList.stream()
                .filter(item -> Objects.nonNull(item)
                        && Objects.equals(DICT_STATUS_ENABLED, item.getStatus())
                        && CharSequenceUtil.equals(FACE_TO_FACE_FOLLOW_UP_NAME, item.getDictLabel()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 回填跟进方式：字典未配置时 ID 置空、名称兜底写"面谈跟进"。
     *
     * @param followUpMode 字典项
     * @param idSetter     跟进方式ID setter
     * @param nameSetter   跟进方式名称 setter
     */
    private void applyFollowUpMode(SysDictData followUpMode,
                                   Consumer<Long> idSetter,
                                   Consumer<String> nameSetter) {
        nameSetter.accept(FACE_TO_FACE_FOLLOW_UP_NAME);
        if (Objects.isNull(followUpMode) || CharSequenceUtil.isBlank(followUpMode.getDictValue())) {
            return;
        }
        try {
            idSetter.accept(Long.valueOf(followUpMode.getDictValue().trim()));
        } catch (NumberFormatException e) {
            log.warn("面谈跟进字典值无法转为数字, dictValue={}", followUpMode.getDictValue());
        }
    }
}
