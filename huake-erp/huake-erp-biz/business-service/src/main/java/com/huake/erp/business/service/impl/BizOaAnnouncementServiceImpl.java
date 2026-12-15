package com.huake.erp.business.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateField;
import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.business.dao.BizOaAnnouncementMapper;
import com.huake.erp.business.dao.BizOaAnnouncementReadMapper;
import com.huake.erp.business.dao.BizOaAnnouncementScopeMapper;
import com.huake.erp.business.dao.BizOaAnnouncementVersionMapper;
import com.huake.erp.business.entity.BizOaAnnouncement;
import com.huake.erp.business.entity.BizOaAnnouncementRead;
import com.huake.erp.business.entity.BizOaAnnouncementScope;
import com.huake.erp.business.entity.BizOaAnnouncementVersion;
import com.huake.erp.business.enums.AnnouncementAttrEnum;
import com.huake.erp.business.enums.AnnouncementCategoryEnum;
import com.huake.erp.business.enums.AnnouncementLevelEnum;
import com.huake.erp.business.enums.AnnouncementNoticeTypeEnum;
import com.huake.erp.business.enums.AnnouncementPublishTypeEnum;
import com.huake.erp.business.enums.AnnouncementScopeTypeEnum;
import com.huake.erp.business.enums.AnnouncementStatusEnum;
import com.huake.erp.business.service.BizOaAnnouncementService;
import com.huake.erp.business.util.check.BizCommonCheckUtils;
import com.huake.erp.business.vo.dto.AnnouncementOptionVo;
import com.huake.erp.business.vo.dto.BizOaAnnouncementScopeDto;
import com.huake.erp.business.vo.req.BizOaAnnouncementOperateVo;
import com.huake.erp.business.vo.req.BizOaAnnouncementSaveVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementDetailVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementPageReqVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementPageRespVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementReadListVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementReadRespVo;
import com.huake.erp.business.vo.resp.BizOaAnnouncementReadSummaryRespVo;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.message.enums.MessagePushEnum;
import com.huake.erp.message.utils.MessagePushUtil;
import com.huake.erp.message.vo.MessageBodyParam;
import com.huake.erp.message.vo.MessagePushParam;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.OaAnnouncementErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysUserQueryService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 行政-通知公告服务层实现
 *
 * @author sunxk
 * @since 2026-08-26
 */
@Slf4j
@Service
public class BizOaAnnouncementServiceImpl implements BizOaAnnouncementService {

    /**
     * 回收站保留天数（删除满该天数后物理清理）
     */
    private static final int RECYCLE_KEEP_DAYS = 30;

    @Resource
    private BizOaAnnouncementMapper announcementMapper;
    @Resource
    private BizOaAnnouncementScopeMapper scopeMapper;
    @Resource
    private BizOaAnnouncementReadMapper readMapper;
    @Resource
    private BizOaAnnouncementVersionMapper versionMapper;
    @Resource
    private SysFileRelatedService fileRelatedService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private SysCodeRuleBillService sysCodeRuleBillService;
    @Resource
    private SysUserQueryService sysUserQueryService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private I18nConverter i18nConverter;

    @Override
    public BaseResult<Page<BizOaAnnouncementPageRespVo>> page(BizOaAnnouncementPageReqVo reqVo) {
        fillUserContext(reqVo, Boolean.FALSE);
        // 管理分页沿用创建人直属上级/向上穿透数据权限，同时补充当前用户已发布接收人范围内的公告。
        reqVo.setIgnorePermission(Boolean.FALSE);
        reqVo.setIncludeRecipientPermission(Boolean.TRUE);
        Page<BizOaAnnouncementPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page = announcementMapper.findList(page, reqVo);
        page.getRecords().forEach(this::fillPageName);
        return BaseResult.ofSuccess(page);
    }

    @Override
    public BaseResult<Page<BizOaAnnouncementPageRespVo>> visiblePage(BizOaAnnouncementPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        fillUserContext(reqVo, Boolean.TRUE);
        reqVo.setUserId(user.getUserId());
        reqVo.setIgnorePermission(true);
        Page<BizOaAnnouncementPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page = announcementMapper.visiblePage(page, reqVo);
        page.getRecords().forEach(this::fillPageName);
        return BaseResult.ofSuccess(page);
    }

    @Override
    public BaseResult<Page<BizOaAnnouncementPageRespVo>> visiblePageApp(BizOaAnnouncementPageReqVo reqVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        fillUserContext(reqVo, Boolean.TRUE);
        reqVo.setUserId(user.getUserId());
        reqVo.setIgnorePermission(true);
        Page<BizOaAnnouncementPageRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        page = announcementMapper.visiblePageApp(page, reqVo);

        // 附件与正文图片（按 objType 区分，复用统一文件关联能力）
        List<Long> announcementIds = page.getRecords().stream().map(BizOaAnnouncementPageRespVo::getAnnouncementId).toList();
        Map<Long, List<BizFileResp>> contentImageMap = fileRelatedSearchService.getFullFileMapByObjId(announcementIds, FileObjTypeEnum.ANNOUNCEMENT_CONTENT.getObjType());
        Map<Long, String> userAvatarMap = sysAccountService.getAvatarMapByUserIds(page.getRecords().stream().map(BizOaAnnouncementPageRespVo::getPublisherId).toList());
        page.getRecords().forEach(v -> {
            fillPageName(v);
            v.setPublisherAvatar(userAvatarMap.get(v.getPublisherId()));
            v.setContentImageList(contentImageMap.getOrDefault(v.getAnnouncementId(), new ArrayList<>()));
        });
        return BaseResult.ofSuccess(page);
    }

    @Override
    public BaseResult<BizOaAnnouncementDetailVo> detail(Long announcementId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BizOaAnnouncement entity = announcementMapper.selectById(announcementId);
        if (entity == null) {
            return BaseResult.ofSuccess(null);
        }
        // 服务端复核：已删除/已撤回(草稿)/失效/无权限时接收人不可查看
//        if (Objects.equals(entity.getStatus(), AnnouncementStatusEnum.DELETED.getValue())) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_DELETED);
//        }
//        boolean manager = isManager(user, entity);
        boolean recipient = isRecipient(user, entity);
        boolean validPublished = Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PUBLISHED.getValue())
                && isInValidity(entity);
//        boolean archived = Objects.equals(entity.getStatus(), AnnouncementStatusEnum.ARCHIVED.getValue());
//        boolean unpublishedOrPending = Objects.equals(entity.getStatus(), AnnouncementStatusEnum.DRAFT.getValue())
//                || Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PENDING_AUDIT.getValue())
//                || Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PENDING_TIMED.getValue());
//        if (unpublishedOrPending && !manager) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_PUBLISHED);
//        }
//        if (archived && !manager) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_ARCHIVED);
//        }
//        if (validPublished && !recipient && !manager) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_INVALID_OR_NO_PERMISSION);
//        }
//        if (Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PUBLISHED.getValue())
//                && !isInValidity(entity) && !manager) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_EXPIRED);
//        }
        if (validPublished && recipient) {
            recordView(entity, user);
        }
        BizOaAnnouncementDetailVo detail = announcementMapper.detail(announcementId, user.getUserId());
        if (detail == null) {
            return BaseResult.ofSuccess(null);
        }
        fillDetailName(detail);
        Map<Long, String> userAvatarMap = sysAccountService.getAvatarMapByUserIds(List.of(detail.getPublisherId()));
        detail.setPublisherAvatar(userAvatarMap.get(detail.getPublisherId()));
        // 附件与正文图片（按 objType 区分，复用统一文件关联能力）
        List<BizFileResp> bizFileResps = fileRelatedSearchService.getFullFileByObjId(announcementId);
        if (CollUtil.isNotEmpty(bizFileResps)) {
            detail.setAttachmentList(bizFileResps.stream().filter(f -> Long.valueOf(FileObjTypeEnum.ANNOUNCEMENT.getObjType()).equals(f.getObjType()))
                    .collect(Collectors.toList()));
            detail.setContentImageList(bizFileResps.stream().filter(f -> Long.valueOf(FileObjTypeEnum.ANNOUNCEMENT_CONTENT.getObjType()).equals(f.getObjType()))
                    .collect(Collectors.toList()));
        }
        List<BizOaAnnouncementScope> scopeList = scopeMapper.selectList(Wrappers.<BizOaAnnouncementScope>lambdaQuery()
                .eq(BizOaAnnouncementScope::getAnnouncementId, announcementId)
                .eq(BizOaAnnouncementScope::getPublishVersion,
                        (Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PUBLISHED.getValue())
                                || Objects.equals(entity.getStatus(), AnnouncementStatusEnum.ARCHIVED.getValue()))
                                && entity.getPublishVersion() != null && entity.getPublishVersion() > 0
                                ? entity.getPublishVersion() : 0)
                .in(BizOaAnnouncementScope::getScopeType, AnnouncementScopeTypeEnum.DEPT.getValue(),
                        AnnouncementScopeTypeEnum.USER.getValue(), AnnouncementScopeTypeEnum.ROLE.getValue()));
        if (CollUtil.isNotEmpty(scopeList)) {
            detail.setScopeList(scopeList.stream().map(s -> {
                BizOaAnnouncementScopeDto dto = new BizOaAnnouncementScopeDto();
                dto.setScopeType(s.getScopeType());
                dto.setTargetId(s.getTargetId());
                dto.setTargetName(s.getTargetName());
                return dto;
            }).collect(Collectors.toList()));
        }
        return BaseResult.ofSuccess(detail);
    }

    @Override
    public BaseResult<List<BizOaAnnouncementReadRespVo>> readList(BizOaAnnouncementReadListVo readListVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BizOaAnnouncement entity = announcementMapper.selectById(readListVo.getAnnouncementId());
        if (entity == null) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_EXIST);
        }
//        if (!isManager(SecurityUtil.getUser(), entity)) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.OPERATION_NO_PERMISSION);
//        }
//        // 阅读明细：仅本组织（有数据范围）的管理人可查看
//        if (!isManager(user, entity)) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NO_READ_PERMISSION);
//        }
        // 阅读明细必须按发布版本展示；不传版本默认当前版本
        Integer version = readListVo.getPublishVersion();
        if (version == null) {
            version = entity.getPublishVersion() == null ? 0 : entity.getPublishVersion();
        }
        final Integer ver = version;
        var wrapper = Wrappers.<BizOaAnnouncementRead>lambdaQuery()
                .eq(BizOaAnnouncementRead::getAnnouncementId, readListVo.getAnnouncementId())
                .eq(BizOaAnnouncementRead::getPublishVersion, ver)
                .eq(readListVo.getReadFlag() != null, BizOaAnnouncementRead::getReadFlag, readListVo.getReadFlag())
                .eq(readListVo.getConfirmFlag() != null, BizOaAnnouncementRead::getConfirmFlag, readListVo.getConfirmFlag())
                .like(CharSequenceUtil.isNotBlank(readListVo.getKeyword()),
                        BizOaAnnouncementRead::getRealName, readListVo.getKeyword());
        List<BizOaAnnouncementRead> result = readMapper.selectList(wrapper);
        Map<Long, String> userAvatarMap = sysAccountService.getAvatarMapByUserIds(result.stream().map(BizOaAnnouncementRead::getUserId).toList());
        List<BizOaAnnouncementReadRespVo> resultList = new ArrayList<>();
        result.forEach(item -> {
            BizOaAnnouncementReadRespVo vo = new BizOaAnnouncementReadRespVo();
            BeanUtil.copyProperties(item, vo);
            vo.setUserAvatar(userAvatarMap.getOrDefault(vo.getUserId(), ""));
            resultList.add(vo);
        });
        return BaseResult.ofSuccess(resultList);
    }

    @Override
    public BaseResult<BizOaAnnouncementReadSummaryRespVo> readSummary(Long announcementId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BizOaAnnouncement entity = announcementMapper.selectById(announcementId);
        if (entity == null) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_EXIST);
        }
        // 统计口径与阅读明细一致，仅公告管理人可查看接收人阅读情况。
//        if (!isManager(user, entity)) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NO_READ_PERMISSION);
//        }
        int publishVersion = entity.getPublishVersion() == null ? 0 : entity.getPublishVersion();
        return BaseResult.ofSuccess(readMapper.readSummary(announcementId, publishVersion));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> save(BizOaAnnouncementSaveVo saveVo) {
        BaseResult<Boolean> scopeCheck = validateScope(saveVo, SecurityUtil.getUser());
        if (!scopeCheck.isSuccess()) {
            return BaseResult.ofFail(scopeCheck.getCode(), scopeCheck.getMsg());
        }
        BaseResult<BizOaAnnouncement> saved = doSaveContent(saveVo);
        if (!saved.isSuccess()) {
            return BaseResult.ofFail(saved.getCode(), saved.getMsg());
        }
        return BaseResult.ofSuccess(saved.getData().getAnnouncementId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> publish(BizOaAnnouncementSaveVo saveVo) {
        BaseResult<Boolean> scopeCheck = validateScope(saveVo, SecurityUtil.getUser());
        if (!scopeCheck.isSuccess()) {
            return BaseResult.ofFail(scopeCheck.getCode(), scopeCheck.getMsg());
        }
        // 传入有效流程模型时必须走保存并提交，避免绕过 PCS 审批。
        if (BizCommonCheckUtils.isEnableApproval(saveVo.getInstanceId())) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.AUDIT_ENABLED_USE_SUBMIT);
        }
        // 重复点击发布：信息已发布则幂等返回，不重复生成版本/消息/阅读快照
        if (saveVo.getAnnouncementId() != null) {
            BizOaAnnouncement existing = announcementMapper.selectById(saveVo.getAnnouncementId());
            if (existing != null && BizCommonCheckUtils.isEnableApproval(existing.getInstanceId())) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.AUDIT_ENABLED_USE_SUBMIT);
            }
            if (existing != null && Objects.equals(existing.getStatus(), AnnouncementStatusEnum.PUBLISHED.getValue())) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_ALREADY_HANDLED);
            }
        }
        BaseResult<BizOaAnnouncement> saved = doSaveContent(saveVo);
        if (!saved.isSuccess()) {
            return BaseResult.ofFail(saved.getCode(), saved.getMsg());
        }
        BizOaAnnouncement entity = saved.getData();
        entity.setFlowStatus(PcsFlowStateEnum.EMPTY.getCode());
        // 定时发布且发布时间未到 → 进入待发布，等待系统任务到点发布
        if (isTimedPending(entity)) {
            entity.setStatus(AnnouncementStatusEnum.PENDING_TIMED.getValue());
            announcementMapper.updateById(entity);
            return BaseResult.ofSuccess(entity.getAnnouncementId());
        }
        publishEffect(entity);
        return BaseResult.ofSuccess(entity.getAnnouncementId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> submit(BizOaAnnouncementSaveVo saveVo) {
        BaseResult<Boolean> scopeCheck = validateScope(saveVo, SecurityUtil.getUser());
        if (!scopeCheck.isSuccess()) {
            return BaseResult.ofFail(scopeCheck.getCode(), scopeCheck.getMsg());
        }
        BizOaAnnouncement existing = saveVo.getAnnouncementId() == null ? null
                : announcementMapper.selectById(saveVo.getAnnouncementId());
        // 只有未提交、驳回或退回状态允许再次发起流程。
        if (saveVo.getAnnouncementId() != null) {
            if (existing == null) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_EXIST);
            }
//            Integer flowStatus = existing.getFlowStatus();
//            if (!Objects.equals(existing.getStatus(), AnnouncementStatusEnum.DRAFT.getValue())
//                    || (flowStatus != null
//                    && !Objects.equals(flowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
//                    && !Objects.equals(flowStatus, PcsFlowStateEnum.REJECTED.getCode())
//                    && !Objects.equals(flowStatus, PcsFlowStateEnum.EMPTY.getCode()))) {
//                return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_ALREADY_HANDLED);
//            }
        }
        BaseResult<BizOaAnnouncement> saved = doSaveContent(saveVo);
        if (!saved.isSuccess()) {
            return BaseResult.ofFail(saved.getCode(), saved.getMsg());
        }
        BizOaAnnouncement entity = saved.getData();
        Long modelId = saveVo.getInstanceId();
        if (modelId == null && existing != null) {
            modelId = existing.getInstanceId();
        }
        if (modelId == null) {
            modelId = 0L;
        }
        entity.setInstanceId(modelId);
        // 提交动作统一先进入审核中；无审核模型时 PCS 会立即触发通过回调。
        entity.setStatus(AnnouncementStatusEnum.PENDING_AUDIT.getValue());
        announcementMapper.updateById(entity);
        SecurityUserInfo user = SecurityUtil.getUser();
        processOperation.createProcess(buildSubmitParam(entity))
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedAfter)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectedAfter)
                .setStateColumn(BizOaAnnouncement::getFlowStatus)
                .setUserId(user.getUserId())
                .start();
        return BaseResult.ofSuccess(entity.getAnnouncementId());
    }

    /**
     * 保存内容（新增/修改草稿信息），不改变生命周期状态
     */
    private BaseResult<BizOaAnnouncement> doSaveContent(BizOaAnnouncementSaveVo saveVo) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BizOaAnnouncement entity = new BizOaAnnouncement();
        BeanUtil.copyProperties(saveVo, entity, Boolean.TRUE);
        if (entity.getAnnounceLevel() == null) {
            entity.setAnnounceLevel(AnnouncementLevelEnum.NORMAL.getValue());
        }
        if (entity.getNoticeAttr() == null) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.NOTICE_ATTR_EMPTY);
        }
        // 标题去除首尾空格，不可仅为空白
        entity.setTitle(entity.getTitle() == null ? null : entity.getTitle().trim());
        if (CharSequenceUtil.isBlank(entity.getTitle())) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.TITLE_EMPTY);
        }
        // 正文必填
        if (CharSequenceUtil.isBlank(entity.getContent())) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.CONTENT_EMPTY);
        }
        // 有效期：失效时间默认设置为23:59:59
        if (entity.getExpireTime() != null) {
            // endOfDay得到 23:59:59.999，减去999毫秒得到 23:59:59.000
            DateTime endDateTime = DateUtil.endOfDay(entity.getExpireTime()).offset(DateField.MILLISECOND, -999);
            entity.setExpireTime(endDateTime);
        }
        if (entity.getExpireTime() != null && entity.getExpireTime().before(new Date())) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.EXPIRE_TIME_INVALID);
        }
        // 有效期：开始不得晚于结束（生效日－失效日）
        if (entity.getExpireTime() != null
                && ((entity.getValidStartTime() != null && entity.getValidStartTime().after(entity.getExpireTime()))
                || (entity.getPublishTime() != null && entity.getPublishTime().after(entity.getExpireTime())))) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.DATE_RANGE_INVALID);
        }
        if (Objects.equals(entity.getPublishType(), AnnouncementPublishTypeEnum.TIMED.getValue())
                && (entity.getPublishTime() == null || !entity.getPublishTime().after(new Date()))) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.PUBLISH_TIME_INVALID);
        }
        entity.setIsPin(Boolean.TRUE.equals(saveVo.getIsPin()));
        if (entity.getIsPin()) {
            entity.setPinTime(new Date());
        } else {
            entity.setPinTime(null);
        }
        entity.setIsReadConfirm(Boolean.TRUE.equals(saveVo.getIsReadConfirm()));
        entity.setScopeDesc(buildScopeDesc(saveVo));
        entity.setOrgId(user.getOrgId());

        boolean update = entity.getAnnouncementId() != null;
        if (update) {
            BizOaAnnouncement old = announcementMapper.selectById(entity.getAnnouncementId());
            if (old == null) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_EXIST);
            }
            if (!isManager(user, old)) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.OPERATION_NO_PERMISSION);
            }
            // 审核中不可修改
            if (Objects.equals(old.getStatus(), AnnouncementStatusEnum.PENDING_AUDIT.getValue())) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.PENDING_AUDIT_CANNOT_EDIT);
            }
            // 修改仅允许草稿状态
            if (!Objects.equals(old.getStatus(), AnnouncementStatusEnum.DRAFT.getValue())) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.ONLY_DRAFT_CAN_EDIT);
            }
            entity.setVersion(old.getVersion());
            if (entity.getFlowStatus() == null) {
                entity.setFlowStatus(old.getFlowStatus());
            }
            if (entity.getInstanceId() == null) {
                entity.setInstanceId(old.getInstanceId());
            }
            if (CharSequenceUtil.isBlank(entity.getNoticeCode())) {
                entity.setNoticeCode(old.getNoticeCode());
            }
            // 乐观锁：并发修改时 updateById 命中行数为0则提示
            int rows = announcementMapper.updateById(entity);
            if (rows == 0) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.CONCURRENT_MODIFIED);
            }
        } else {
            entity.setAnnouncementId(IdWorker.getId());
            entity.setPublisherId(user.getUserId());
            entity.setPublisherName(user.getRealName());
            entity.setStatus(AnnouncementStatusEnum.DRAFT.getValue());
            entity.setInstanceId(saveVo.getInstanceId() == null ? 0L : saveVo.getInstanceId());
            entity.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
            entity.setPublishVersion(0);
            entity.setCreateName(user.getRealName());
            GeneratorCodeParamVo paramVo = new GeneratorCodeParamVo(SysRuleBillCodeEnum.ANNOUNCEMENT, BizSourceBillTypeEnum.ANNOUNCEMENT,
                    entity.getAnnouncementId(), saveVo.getNoticeCode(), user.getOrgId(), user.getTenantId());
            entity.setNoticeCode(sysCodeRuleBillService.getCodeAndValidRepeat(paramVo));
            announcementMapper.insert(entity);
        }
        // 保存发布范围明细
        saveScope(entity.getAnnouncementId(), saveVo);
        // 保存附件与正文图片（按 objType 区分，复用统一文件关联能力）
        saveAttachments(entity.getAnnouncementId(), saveVo, user);
        return BaseResult.ofSuccess(entity);
    }

    /**
     * 发布副作用：新建发布版本、接收人快照、阅读记录、系统消息
     */
    private void publishEffect(BizOaAnnouncement entity) {
        publishEffect(entity, false);
    }

    /**
     * 发布公告并生成版本、接收人及消息副作用。
     *
     * @param entity    待发布公告
     * @param scheduler 是否由无登录上下文的定时任务触发
     */
    private void publishEffect(BizOaAnnouncement entity, boolean scheduler) {
        if (Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PUBLISHED.getValue())) {
            return;
        }
        SecurityUserInfo user = getPublishUser(entity);
        int nextVersion = (entity.getPublishVersion() == null ? 0 : entity.getPublishVersion()) + 1;
        entity.setPublishVersion(nextVersion);
        entity.setStatus(AnnouncementStatusEnum.PUBLISHED.getValue());
        // 只有真正发布时才固化置顶时间，避免草稿阶段的客户端时间影响排序。
        entity.setPinTime(Boolean.TRUE.equals(entity.getIsPin()) ? new Date() : null);
        entity.setAuditBy(user.getUserId());
        entity.setAuditName(user.getRealName());
        entity.setAuditTime(new Date());
        if (entity.getPublishTime() == null) {
            if (Objects.equals(entity.getPublishType(), AnnouncementPublishTypeEnum.TIMED.getValue())
                    && entity.getValidStartTime() != null) {
                entity.setPublishTime(entity.getValidStartTime());
            } else {
                entity.setPublishTime(new Date());
            }
        }
        if (entity.getValidStartTime() == null) {
            entity.setValidStartTime(entity.getPublishTime());
        }
        int updatedRows;
        if (scheduler) {
            Integer expectedVersion = entity.getVersion() == null ? 0 : entity.getVersion();
            updatedRows = announcementMapper.publishByScheduler(entity.getAnnouncementId(),
                    expectedVersion, nextVersion, entity.getPublishTime(), entity.getValidStartTime(), entity.getAuditTime());
        } else {
            updatedRows = announcementMapper.updateById(entity);
        }
        if (updatedRows == 0) {
            log.info("公告{}已被其他线程发布，跳过重复发布", entity.getAnnouncementId());
            return;
        }
        saveVersionSnapshot(entity, nextVersion, user);
        snapshotScope(entity.getAnnouncementId(), nextVersion);
        // 展开接收人快照并返回接收人ID，用于系统消息
        List<Long> recipientIds = expandRecipients(entity, user);
        // 每次成功发布为接收人写入系统通知消息（失败不影响发布）
        sendPushMessage(entity, user, recipientIds);
    }

    /**
     * PCS 审核通过回调：定时公告先进入待发布，其余公告立即发布。
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedAfter(Long announcementId) {
        BizOaAnnouncement entity = announcementMapper.selectById(announcementId);
        if (entity == null) {
            return PcsBizEventResult.fail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_EXIST);
        }
        if (Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PUBLISHED.getValue())
                || Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PENDING_TIMED.getValue())) {
            return PcsBizEventResult.success();
        }
        if (!Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PENDING_AUDIT.getValue())) {
            return PcsBizEventResult.fail(OaAnnouncementErrorCode.ONLY_PENDING_CAN_APPROVE);
        }
        entity.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        if (isTimedPending(entity)) {
            SecurityUserInfo user = getPublishUser(entity);
            entity.setStatus(AnnouncementStatusEnum.PENDING_TIMED.getValue());
            entity.setAuditBy(user.getUserId());
            entity.setAuditName(user.getRealName());
            entity.setAuditTime(new Date());
            announcementMapper.updateById(entity);
        } else {
            publishEffect(entity);
        }
        return PcsBizEventResult.success();
    }

    /**
     * PCS 审核驳回回调：回到草稿，保留 PCS 驳回状态以支持再次提交。
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejectedAfter(Long announcementId) {
        BizOaAnnouncement entity = announcementMapper.selectById(announcementId);
        if (entity == null) {
            return PcsBizEventResult.fail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_EXIST);
        }
        if (Objects.equals(entity.getStatus(), AnnouncementStatusEnum.DRAFT.getValue())
                && Objects.equals(entity.getFlowStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
            return PcsBizEventResult.success();
        }
        if (!Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PENDING_AUDIT.getValue())) {
            return PcsBizEventResult.fail(OaAnnouncementErrorCode.ONLY_PENDING_CAN_REJECT);
        }
        entity.setStatus(AnnouncementStatusEnum.DRAFT.getValue());
        entity.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        announcementMapper.updateById(entity);
        return PcsBizEventResult.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> recall(Long announcementId) {
        BizOaAnnouncement entity = announcementMapper.selectById(announcementId);
        if (entity == null) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_EXIST);
        }
        if (!isManager(SecurityUtil.getUser(), entity)) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.OPERATION_NO_PERMISSION);
        }
        // 已发布 或 待发布 才能撤回
        if (!Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PUBLISHED.getValue()) && !Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PENDING_TIMED.getValue())) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.ONLY_PUBLISHED_CAN_RECALL);
        }
        // 撤回时 定时公告需要更新发布时间 如果发布时间在当前时间之前 则设置为null 否则保持不变 非定时公告直接设置为null
        if (entity.getPublishTime() != null) {
            if (Objects.equals(entity.getPublishType(), AnnouncementPublishTypeEnum.TIMED.getValue())) {
                if (entity.getPublishTime().before(new Date())) {
                    entity.setPublishTime(null);
                }
            } else {
                entity.setPublishTime(null);
            }
        }
        // 撤回 → 草稿，停止接收人可见性；后续重发使用新发布版本
        entity.setStatus(AnnouncementStatusEnum.DRAFT.getValue());
        if (BizCommonCheckUtils.isEnableApproval(entity.getInstanceId())) {
            processOperation.disable(announcementId);
            entity.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        } else {
            entity.setFlowStatus(PcsFlowStateEnum.EMPTY.getCode());
        }
        announcementMapper.updateById(entity);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> archive(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.SELECT_ARCHIVE);
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        Date now = new Date();
        for (Long id : ids) {
            BizOaAnnouncement entity = announcementMapper.selectById(id);
            if (entity == null) {
                continue;
            }
            if (!isManager(user, entity)) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.OPERATION_NO_PERMISSION);
            }
            if (Objects.equals(entity.getStatus(), AnnouncementStatusEnum.ARCHIVED.getValue())) {
                continue;
            }
            if (!Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PUBLISHED.getValue())) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.ONLY_PUBLISHED_CAN_ARCHIVE);
            }
            entity.setStatus(AnnouncementStatusEnum.ARCHIVED.getValue());
            entity.setArchiveBy(user.getUserId());
            entity.setArchiveName(user.getRealName());
            entity.setArchiveDate(now);
            announcementMapper.updateById(entity);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> unarchive(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.SELECT_UNARCHIVE);
        }
        for (Long id : ids) {
            BizOaAnnouncement entity = announcementMapper.selectById(id);
            if (entity == null) {
                continue;
            }
            if (!isManager(SecurityUtil.getUser(), entity)) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.OPERATION_NO_PERMISSION);
            }
            if (!Objects.equals(entity.getStatus(), AnnouncementStatusEnum.ARCHIVED.getValue())) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.ONLY_ARCHIVED_CAN_UNARCHIVE);
            }
            // 取消归档回已发布，保留原发布版本与阅读数据，不重新审核、不重置统计
            entity.setStatus(AnnouncementStatusEnum.PUBLISHED.getValue());
            announcementMapper.updateById(entity);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    @Override
    public BaseResult<Boolean> pin(BizOaAnnouncementOperateVo operateVo) {
        BizOaAnnouncement entity = announcementMapper.selectById(operateVo.getAnnouncementId());
        if (entity == null) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_EXIST);
        }
        if (!isManager(SecurityUtil.getUser(), entity)) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.OPERATION_NO_PERMISSION);
        }
        boolean pin = Boolean.TRUE.equals(operateVo.getIsPin());
        entity.setIsPin(pin);
        // 置顶时间由服务端记录，保证排序依据可信且不受客户端时间影响。
        entity.setPinTime(pin ? new Date() : null);
        announcementMapper.updateById(entity);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> delete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.SELECT_DELETE);
        }
        Date now = new Date();
        for (Long id : ids) {
            BizOaAnnouncement entity = announcementMapper.selectById(id);
            if (entity == null) {
                continue;
            }
            if (!isManager(SecurityUtil.getUser(), entity)) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.OPERATION_NO_PERMISSION);
            }
            if (Objects.equals(entity.getStatus(), AnnouncementStatusEnum.DELETED.getValue())) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.ALREADY_DELETED);
            }
            if (Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PENDING_AUDIT.getValue())) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.PENDING_AUDIT_CANNOT_DELETE);
            }
            if (Objects.equals(entity.getStatus(), AnnouncementStatusEnum.ARCHIVED.getValue())) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.ARCHIVED_CANNOT_DELETE);
            }
            // 记录删除前生命周期状态，用于恢复回滚；停止接收人可见性
            entity.setPreDeleteStatus(entity.getStatus());
            entity.setStatus(AnnouncementStatusEnum.DELETED.getValue());
            entity.setDeletedTime(now);
            // 删除时自动取消置顶
            entity.setPinTime(null);
            entity.setIsPin(false);
            announcementMapper.updateById(entity);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> restore(Long announcementId) {
        BizOaAnnouncement entity = announcementMapper.selectById(announcementId);
        if (entity == null) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_EXIST);
        }
        if (!isManager(SecurityUtil.getUser(), entity)) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.OPERATION_NO_PERMISSION);
        }
        if (!Objects.equals(entity.getStatus(), AnnouncementStatusEnum.DELETED.getValue())) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.ONLY_RECYCLE_CAN_RESTORE);
        }
        // 恢复到删除前状态
        int preStatus = entity.getPreDeleteStatus() == null
                ? AnnouncementStatusEnum.DRAFT.getValue() : entity.getPreDeleteStatus();
        if (preStatus == AnnouncementStatusEnum.PENDING_TIMED.getValue()) {
            // 待发布：已过发布时间 → 恢复草稿；未到时间 → 恢复待发布
            if (entity.getPublishTime() != null && entity.getPublishTime().before(new Date())) {
                preStatus = AnnouncementStatusEnum.DRAFT.getValue();
            }
        } else if (preStatus != AnnouncementStatusEnum.PUBLISHED.getValue()
                && preStatus != AnnouncementStatusEnum.DRAFT.getValue()) {
            preStatus = AnnouncementStatusEnum.DRAFT.getValue();
        }
        entity.setStatus(preStatus);
        entity.setPreDeleteStatus(null);
        entity.setDeletedTime(null);
        announcementMapper.updateById(entity);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> permanentDelete(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.SELECT_PERMANENT_DELETE);
        }
        // 同步清理附件与正文图片关联
        fileRelatedService.deleteFileRelatedByObjIdsAndObjType(ids, FileObjTypeEnum.ANNOUNCEMENT.getObjType());
        fileRelatedService.deleteFileRelatedByObjIdsAndObjType(ids, FileObjTypeEnum.ANNOUNCEMENT_CONTENT.getObjType());
        announcementMapper.physicalDeleteByIds(ids);
        scopeMapper.physicalDeleteByAnnouncementIds(ids);
        readMapper.physicalDeleteByAnnouncementIds(ids);
        versionMapper.physicalDeleteByAnnouncementIds(ids);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> acknowledge(Long announcementId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        BizOaAnnouncement entity = announcementMapper.selectById(announcementId);
        if (entity == null) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_NOT_EXIST);
        }
//        if (!Boolean.TRUE.equals(entity.getIsReadConfirm())) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.READ_CONFIRM_NOT_OPEN);
//        }
//        if (!isInValidity(entity)) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_INVALID_OR_NO_PERMISSION);
//        }
//        if (!isRecipient(user, entity)) {
//            return BaseResult.ofFail(OaAnnouncementErrorCode.ANNOUNCEMENT_INVALID_OR_NO_PERMISSION);
//        }
        int version = entity.getPublishVersion() == null ? 0 : entity.getPublishVersion();
        BizOaAnnouncementRead read = readMapper.selectOne(Wrappers.<BizOaAnnouncementRead>lambdaQuery()
                .eq(BizOaAnnouncementRead::getAnnouncementId, announcementId)
                .eq(BizOaAnnouncementRead::getPublishVersion, version)
                .eq(BizOaAnnouncementRead::getUserId, user.getUserId()));
        if (read == null) {
            read = new BizOaAnnouncementRead();
            read.setId(IdUtil.getSnowflakeNextId());
            read.setAnnouncementId(announcementId);
            read.setPublishVersion(version);
            read.setUserId(user.getUserId());
            read.setRealName(user.getRealName());
            read.setTenantId(user.getTenantId());
            read.setCreateBy(user.getUserId());
            read.setUpdateBy(user.getUserId());
            read.setCreateTime(new Date());
            read.setUpdateTime(new Date());
            read.setDeleteFlag(0);
            read.setReadFlag(Boolean.FALSE);
        }
        // 已知晓不等同于已读；记录确认人/时间/版本，不允许撤销（重复确认幂等）
        read.setConfirmFlag(Boolean.TRUE);
        read.setConfirmBy(user.getUserId());
        read.setConfirmTime(new Date());
        read.setUpdateTime(new Date());
        if (read.getId() == null) {
            readMapper.insert(read);
        } else {
            readMapper.updateById(read);
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> cleanup() {
        // 1. 到点发布待发布公告
        publishTimedAnnouncements();
        // 2. 回收站满30个自然日物理清理
        List<Long> expiredIds = announcementMapper.selectRecycleExpiredIds(RECYCLE_KEEP_DAYS);
        if (CollUtil.isNotEmpty(expiredIds)) {
            try {
                // 同步清理附件与正文图片关联
                fileRelatedService.deleteFileRelatedByObjIdsAndObjType(expiredIds, FileObjTypeEnum.ANNOUNCEMENT.getObjType());
                fileRelatedService.deleteFileRelatedByObjIdsAndObjType(expiredIds, FileObjTypeEnum.ANNOUNCEMENT_CONTENT.getObjType());
                readMapper.physicalDeleteByAnnouncementIds(expiredIds);
                scopeMapper.physicalDeleteByAnnouncementIds(expiredIds);
                versionMapper.physicalDeleteByAnnouncementIds(expiredIds);
                announcementMapper.physicalDeleteByIds(expiredIds);
                log.info("回收站物理清理完成，清理公告数：{}", expiredIds.size());
            } catch (Exception e) {
                // 失败下一周期重试，记录失败原因
                log.error("回收站物理清理失败，待下周期重试，公告ID：{}", expiredIds, e);
            }
        }
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    @Override
    public BaseResult<Long> workbenchUnreadCount() {
        SecurityUserInfo user = SecurityUtil.getUser();
        return BaseResult.ofSuccess(announcementMapper.countUnread(user.getUserId()));
    }


    @Override
    public BaseResult<List<AnnouncementOptionVo>> options(String type) {
        // 枚举选项统一按当前请求语言翻译，避免直接返回枚举中的默认中文描述。
        if ("noticeType".equals(type)) {
            return BaseResult.ofSuccess(translateOptions(AnnouncementNoticeTypeEnum.values(), AnnouncementNoticeTypeEnum::getValue,
                    AnnouncementNoticeTypeEnum::getI18nKey));
        } else if ("category".equals(type) || "contentCategory".equals(type)) {
            return BaseResult.ofSuccess(translateOptions(AnnouncementCategoryEnum.values(), AnnouncementCategoryEnum::getValue,
                    AnnouncementCategoryEnum::getI18nKey));
        } else if ("level".equals(type) || "announceLevel".equals(type)) {
            return BaseResult.ofSuccess(translateOptions(AnnouncementLevelEnum.values(), AnnouncementLevelEnum::getValue,
                    AnnouncementLevelEnum::getI18nKey));
        } else if ("scopeType".equals(type)) {
            return BaseResult.ofSuccess(translateOptions(AnnouncementScopeTypeEnum.values(), AnnouncementScopeTypeEnum::getValue,
                    AnnouncementScopeTypeEnum::getI18nKey));
        } else if ("status".equals(type)) {
            return BaseResult.ofSuccess(translateOptions(AnnouncementStatusEnum.values(), AnnouncementStatusEnum::getValue,
                    AnnouncementStatusEnum::getI18nKey));
        } else if ("flowStatus".equals(type)) {
            return BaseResult.ofSuccess(translateOptions(PcsFlowStateEnum.values(), PcsFlowStateEnum::getCode,
                    PcsFlowStateEnum::getI18nKey));
        } else if ("noticeAttr".equals(type) || "attr".equals(type)) {
            return BaseResult.ofSuccess(translateOptions(AnnouncementAttrEnum.values(), AnnouncementAttrEnum::getValue,
                    AnnouncementAttrEnum::getI18nKey));
        } else if ("publishType".equals(type)) {
            return BaseResult.ofSuccess(translateOptions(AnnouncementPublishTypeEnum.values(), AnnouncementPublishTypeEnum::getValue,
                    AnnouncementPublishTypeEnum::getI18nKey));
        }
        return BaseResult.ofFail(OaAnnouncementErrorCode.UNKNOWN_ENUM_TYPE);
    }

    /**
     * 创建人漏斗筛选
     */
    @Override
    public BaseResult<Page<UserIdName>> funnelCreator(BizOaAnnouncementPageReqVo reqVo) {
        fillUserContext(reqVo, Boolean.FALSE);
        Page<UserIdName> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(announcementMapper.funnelCreator(page, reqVo));
    }

    /*============================ 私有方法 ============================*/

    /**
     * 按当前请求语言转换枚举下拉选项。
     *
     * @param values      枚举值
     * @param valueGetter 选项值提取器
     * @param keyGetter   国际化 key 提取器
     * @param <E>         枚举类型
     * @return 国际化下拉选项
     */
    private <E> List<AnnouncementOptionVo> translateOptions(E[] values,
                                                            Function<E, Integer> valueGetter,
                                                            Function<E, String> keyGetter) {
        return Arrays.stream(values)
                .map(e -> new AnnouncementOptionVo(valueGetter.apply(e),
                        i18nConverter.convertConstant(keyGetter.apply(e), UserLocaleContextHolder.getLocale())))
                .collect(Collectors.toList());
    }

    private void fillUserContext(BizOaAnnouncementPageReqVo reqVo, Boolean onlyVisible) {
        SecurityUserInfo user = SecurityUtil.getUser();
        reqVo.setUserId(user.getUserId());
        reqVo.setOrgId(user.getOrgId());
        reqVo.setTenantId(user.getTenantId());
        reqVo.setOnlyVisible(onlyVisible);
        if (reqVo.getTimeEnd() != null) {
            reqVo.setTimeEnd(DateUtil.endOfDay(reqVo.getTimeEnd()));
        }
    }

    private void fillPageName(BizOaAnnouncementPageRespVo vo) {
        AnnouncementCategoryEnum category = AnnouncementCategoryEnum.getByValue(vo.getContentCategory());
        vo.setContentCategoryName(category == null ? null : i18nConverter.convertConstant(category.getI18nKey(), UserLocaleContextHolder.getLocale()));
        AnnouncementLevelEnum level = AnnouncementLevelEnum.getByValue(vo.getAnnounceLevel());
        vo.setAnnounceLevelName(level == null ? null : i18nConverter.convertConstant(level.getI18nKey(), UserLocaleContextHolder.getLocale()));
        AnnouncementAttrEnum attr = AnnouncementAttrEnum.getByValue(vo.getNoticeAttr());
        vo.setNoticeAttrName(attr == null ? null : i18nConverter.convertConstant(attr.getI18nKey(), UserLocaleContextHolder.getLocale()));
        AnnouncementStatusEnum status = AnnouncementStatusEnum.getByValue(vo.getStatus());
        vo.setStatusName(status == null ? null : i18nConverter.convertConstant(status.getI18nKey(), UserLocaleContextHolder.getLocale()));
        PcsFlowStateEnum flowState = PcsFlowStateEnum.getByCode(vo.getFlowStatus());
        vo.setFlowStatusName(flowState == null ? null : i18nConverter.convertConstant(flowState.getI18nKey(), UserLocaleContextHolder.getLocale()));
    }

    private void fillDetailName(BizOaAnnouncementDetailVo vo) {
        AnnouncementCategoryEnum category = AnnouncementCategoryEnum.getByValue(vo.getContentCategory());
        vo.setContentCategoryName(category == null ? null : i18nConverter.convertConstant(category.getI18nKey(), UserLocaleContextHolder.getLocale()));
        AnnouncementLevelEnum level = AnnouncementLevelEnum.getByValue(vo.getAnnounceLevel());
        vo.setAnnounceLevelName(level == null ? null : i18nConverter.convertConstant(level.getI18nKey(), UserLocaleContextHolder.getLocale()));
        AnnouncementAttrEnum attr = AnnouncementAttrEnum.getByValue(vo.getNoticeAttr());
        vo.setNoticeAttrName(attr == null ? null : i18nConverter.convertConstant(attr.getI18nKey(), UserLocaleContextHolder.getLocale()));
        AnnouncementStatusEnum status = AnnouncementStatusEnum.getByValue(vo.getStatus());
        vo.setStatusName(status == null ? null : i18nConverter.convertConstant(status.getI18nKey(), UserLocaleContextHolder.getLocale()));
        PcsFlowStateEnum flowState = PcsFlowStateEnum.getByCode(vo.getFlowStatus());
        vo.setFlowStatusName(flowState == null ? null : i18nConverter.convertConstant(flowState.getI18nKey(), UserLocaleContextHolder.getLocale()));
    }

    /**
     * 构造 PCS 公告提交参数。
     */
    private PcsSubmitParam buildSubmitParam(BizOaAnnouncement entity) {
        PcsSubmitParam param = new PcsSubmitParam();
        param.setModelId(entity.getInstanceId());
        param.setFormId(entity.getAnnouncementId());
        param.setFormCode(entity.getNoticeCode());
        param.setPreparedBy(entity.getCreateBy());
        param.setPreparedName(entity.getPublisherName());
        param.setBillType(BizSourceBillTypeEnum.ANNOUNCEMENT.getValue());
        param.setBizFormData(entity);
        return param;
    }

    /**
     * 保存发布范围明细
     */
    private void saveScope(Long announcementId, BizOaAnnouncementSaveVo saveVo) {
        scopeMapper.delete(Wrappers.<BizOaAnnouncementScope>lambdaQuery()
                .eq(BizOaAnnouncementScope::getAnnouncementId, announcementId)
                .eq(BizOaAnnouncementScope::getPublishVersion, 0));
        if (CollUtil.isNotEmpty(saveVo.getScopeList())) {
            List<BizOaAnnouncementScope> scopeList = saveVo.getScopeList().stream()
                    .filter(d -> Objects.equals(d.getScopeType(), AnnouncementScopeTypeEnum.DEPT.getValue())
                            || Objects.equals(d.getScopeType(), AnnouncementScopeTypeEnum.USER.getValue())
                            || Objects.equals(d.getScopeType(), AnnouncementScopeTypeEnum.ROLE.getValue()))
                    .map(d -> {
                        BizOaAnnouncementScope scope = new BizOaAnnouncementScope();
                        scope.setAnnouncementId(announcementId);
                        scope.setPublishVersion(0);
                        scope.setScopeType(d.getScopeType());
                        scope.setTargetId(d.getTargetId());
                        scope.setTargetName(d.getTargetName());
                        scope.setSourceType(scopeTypeName(d.getScopeType()));
                        return scope;
                    }).collect(Collectors.toList());
            if (CollUtil.isNotEmpty(scopeList)) {
                scopeList.stream().collect(Collectors.toMap(
                                s -> s.getScopeType() + ":" + s.getTargetId(), s -> s,
                                (left, right) -> left, java.util.LinkedHashMap::new))
                        .values().forEach(scopeMapper::insert);
            }
        }
    }

    /**
     * 校验发布范围及其当前有效接收人，防止发布出空快照或跨组织数据。
     */
    private BaseResult<Boolean> validateScope(BizOaAnnouncementSaveVo saveVo, SecurityUserInfo user) {
        if (saveVo == null || user == null || saveVo.getScopeType() == null) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.SCOPE_EMPTY);
        }
        if (Objects.equals(saveVo.getScopeType(), AnnouncementScopeTypeEnum.ALL.getValue())) {
            return CollUtil.isEmpty(announcementMapper.selectAllOrgUsers(user.getOrgId()))
                    ? BaseResult.ofFail(OaAnnouncementErrorCode.SCOPE_RECIPIENT_EMPTY)
                    : BaseResult.ofSuccess(Boolean.TRUE);
        }
        if (CollUtil.isEmpty(saveVo.getScopeList())) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.SCOPE_EMPTY);
        }
        List<BizOaAnnouncementScopeDto> scopes = saveVo.getScopeList().stream()
                .filter(Objects::nonNull)
                .filter(s -> s.getTargetId() != null)
                .filter(s -> Objects.equals(s.getScopeType(), AnnouncementScopeTypeEnum.DEPT.getValue())
                        || Objects.equals(s.getScopeType(), AnnouncementScopeTypeEnum.USER.getValue())
                        || Objects.equals(s.getScopeType(), AnnouncementScopeTypeEnum.ROLE.getValue())).toList();
        if (scopes.isEmpty()) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.SCOPE_TARGET_INVALID);
        }
        List<Long> deptIds = scopes.stream().filter(s -> Objects.equals(s.getScopeType(), AnnouncementScopeTypeEnum.DEPT.getValue()))
                .map(BizOaAnnouncementScopeDto::getTargetId).distinct().collect(Collectors.toList());
        List<Long> userIds = scopes.stream().filter(s -> Objects.equals(s.getScopeType(), AnnouncementScopeTypeEnum.USER.getValue()))
                .map(BizOaAnnouncementScopeDto::getTargetId).distinct().collect(Collectors.toList());
        List<Long> roleIds = scopes.stream().filter(s -> Objects.equals(s.getScopeType(), AnnouncementScopeTypeEnum.ROLE.getValue()))
                .map(BizOaAnnouncementScopeDto::getTargetId).distinct().collect(Collectors.toList());
        List<SysUser> users = new ArrayList<>();
        if (CollUtil.isNotEmpty(deptIds)
                && announcementMapper.countValidDeptIds(deptIds, user.getOrgId()) != deptIds.size()) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.SCOPE_TARGET_INVALID);
        }
        if (CollUtil.isNotEmpty(roleIds)
                && announcementMapper.countValidRoleIds(roleIds, user.getOrgId()) != roleIds.size()) {
            return BaseResult.ofFail(OaAnnouncementErrorCode.SCOPE_TARGET_INVALID);
        }
        if (CollUtil.isNotEmpty(deptIds)) {
            users.addAll(announcementMapper.selectUsersByDeptIds(deptIds, user.getOrgId()));
        }
        if (CollUtil.isNotEmpty(userIds)) {
            List<SysUser> directUsers = announcementMapper.selectUsersByUserIds(userIds, user.getOrgId());
            if (directUsers.size() != userIds.size()) {
                return BaseResult.ofFail(OaAnnouncementErrorCode.SCOPE_TARGET_INVALID);
            }
            users.addAll(directUsers);
        }
        if (CollUtil.isNotEmpty(roleIds)) {
            users.addAll(announcementMapper.selectUsersByRoleIds(roleIds, user.getTenantId(), user.getOrgId()));
        }
        return users.stream().map(SysUser::getUserId).filter(Objects::nonNull).distinct().findAny().isPresent()
                ? BaseResult.ofSuccess(Boolean.TRUE)
                : BaseResult.ofFail(OaAnnouncementErrorCode.SCOPE_RECIPIENT_EMPTY);
    }

    private String scopeTypeName(Integer scopeType) {
        if (Objects.equals(scopeType, AnnouncementScopeTypeEnum.DEPT.getValue())) {
            return "DEPT";
        }
        if (Objects.equals(scopeType, AnnouncementScopeTypeEnum.USER.getValue())) {
            return "USER";
        }
        if (Objects.equals(scopeType, AnnouncementScopeTypeEnum.ROLE.getValue())) {
            return "ROLE";
        }
        return "ALL";
    }

    /**
     * 将草稿范围复制为本次发布版本快照，保证后续编辑不影响历史版本。
     */
    private void snapshotScope(Long announcementId, int publishVersion) {
        List<BizOaAnnouncementScope> draftScopes = scopeMapper.selectByAnnouncementVersion(announcementId, 0);
        if (CollUtil.isEmpty(draftScopes)) {
            return;
        }
        draftScopes.forEach(scope -> {
            scope.setId(IdUtil.getSnowflakeNextId());
            scope.setPublishVersion(publishVersion);
        });
        scopeMapper.batchInsertSnapshot(draftScopes);
    }

    /**
     * 保存发布版本正文、发布配置及附件快照。
     */
    private void saveVersionSnapshot(BizOaAnnouncement entity, int publishVersion, SecurityUserInfo user) {
        BizOaAnnouncementVersion version = new BizOaAnnouncementVersion();
        version.setId(IdUtil.getSnowflakeNextId());
        version.setAnnouncementId(entity.getAnnouncementId());
        version.setPublishVersion(publishVersion);
        version.setTitle(entity.getTitle());
        version.setContent(entity.getContent());
        version.setScopeType(entity.getScopeType());
        version.setScopeDesc(entity.getScopeDesc());
        version.setPublishType(entity.getPublishType());
        version.setPublishTime(entity.getPublishTime());
        version.setValidStartTime(entity.getValidStartTime());
        version.setExpireTime(entity.getExpireTime());
        version.setIsPin(entity.getIsPin());
        version.setPinTime(entity.getPinTime());
        version.setIsReadConfirm(entity.getIsReadConfirm());
        version.setAttachmentSnapshot(JSON.toJSONString(fileRelatedService.queryFilesByObjIdAndType(
                entity.getAnnouncementId(), FileObjTypeEnum.ANNOUNCEMENT.getObjType())));
        version.setTenantId(user.getTenantId());
        version.setCreateBy(user.getUserId());
        version.setUpdateBy(user.getUserId());
        version.setCreateTime(new Date());
        version.setUpdateTime(new Date());
        version.setDeleteFlag(0);
        versionMapper.insertIgnore(version);
    }

    /**
     * 保存附件与正文图片（复用统一文件关联，objType 区分附件/正文图片）
     */
    private void saveAttachments(Long announcementId, BizOaAnnouncementSaveVo saveVo, SecurityUserInfo user) {
        // 修改场景先清空旧附件关联，避免残留
//        fileRelatedService.deleteFileRelatedByObjIdsAndObjType(Collections.singletonList(announcementId),
//                FileObjTypeEnum.ANNOUNCEMENT.getObjType());
//        fileRelatedService.deleteFileRelatedByObjIdsAndObjType(Collections.singletonList(announcementId),
//                FileObjTypeEnum.ANNOUNCEMENT_CONTENT.getObjType());
        if (CollUtil.isNotEmpty(saveVo.getAttachmentFileIds())) {
            sysFileService.updateFileRelated(saveVo.getAttachmentFileIds(), announcementId);
        }
        if (CollUtil.isNotEmpty(saveVo.getContentFileIds())) {
            sysFileService.updateFileRelated(saveVo.getContentFileIds(), announcementId);
        }
    }


    /**
     * 构建发布范围描述
     */
    private String buildScopeDesc(BizOaAnnouncementSaveVo saveVo) {
        if (Objects.equals(saveVo.getScopeType(), AnnouncementScopeTypeEnum.ALL.getValue())) {
            return "全体员工";
        }
        if (CollUtil.isEmpty(saveVo.getScopeList())) {
            return "";
        }
        return saveVo.getScopeList().stream()
                .map(BizOaAnnouncementScopeDto::getTargetName)
                .filter(CharSequenceUtil::isNotBlank)
                .distinct()
                .collect(Collectors.joining(","));
    }

    /**
     * 是否本组织管理人（管理数据范围：本组织）
     */
    private boolean isManager(SecurityUserInfo user, BizOaAnnouncement entity) {
        if (user == null || entity.getOrgId() == null || !Objects.equals(entity.getOrgId(), user.getOrgId())) {
            return false;
        }
        if (Objects.equals(entity.getCreateBy(), user.getUserId())) {
            return true;
        }
        if (entity.getCreateBy() == null) {
            return false;
        }
        Set<Long> users = sysUserQueryService.selectUserAllLeaderAndGeneralManager(user.getUserId(), user.getOrgId());
        return users.contains(user.getUserId());
    }

    /**
     * 是否命中当前有效发布版本的接收人快照
     */
    private boolean isRecipient(SecurityUserInfo user, BizOaAnnouncement entity) {
        int version = entity.getPublishVersion() == null ? 0 : entity.getPublishVersion();
        Long count = readMapper.selectCount(Wrappers.<BizOaAnnouncementRead>lambdaQuery()
                .eq(BizOaAnnouncementRead::getAnnouncementId, entity.getAnnouncementId())
                .eq(BizOaAnnouncementRead::getPublishVersion, version)
                .eq(BizOaAnnouncementRead::getUserId, user.getUserId()));
        return count != null && count > 0;
    }

    /**
     * 是否处于有效期内（已发布且未超过失效时间）
     */
    private boolean isInValidity(BizOaAnnouncement entity) {
        if (!Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PUBLISHED.getValue())) {
            return false;
        }
        Date now = new Date();
        if (entity.getPublishTime() != null && entity.getPublishTime().after(now)) {
            return false;
        }
        return entity.getExpireTime() == null || !entity.getExpireTime().before(now);
    }

    /**
     * 是否定时发布且发布时间未到（用于进入待发布状态判断）
     */
    private boolean isTimedPending(BizOaAnnouncement entity) {
        return Objects.equals(entity.getPublishType(), AnnouncementPublishTypeEnum.TIMED.getValue())
                && entity.getPublishTime() != null
                && entity.getPublishTime().after(new Date());
    }

    /**
     * 获取发布上下文用户：定时任务无登录用户时，用公告发布人信息兜底
     */
    private SecurityUserInfo getPublishUser(BizOaAnnouncement entity) {
        SecurityUserInfo sysUser = new SecurityUserInfo();
        sysUser.setUserId(entity.getPublisherId());
        sysUser.setRealName(entity.getPublisherName());
        sysUser.setOrgId(entity.getOrgId());
        sysUser.setTenantId(entity.getTenantId());
        return sysUser;
    }

    /**
     * 到点发布待发布公告（供定时任务调用，仅执行一次）
     */
    private void publishTimedAnnouncements() {
        List<Long> timedIds = announcementMapper.selectPendingTimedIds(new Date());
        if (CollUtil.isEmpty(timedIds)) {
            return;
        }
        for (Long id : timedIds) {
            BizOaAnnouncement entity = announcementMapper.queryById(id);
            if (entity != null && Objects.equals(entity.getStatus(), AnnouncementStatusEnum.PENDING_TIMED.getValue())) {
                publishEffect(entity, true);
            }
        }
    }

    /**
     * 记录已读：接收人打开有效已发布版本时记录；重复打开仅更新最后阅读时间，不重复计数
     */
    private void recordView(BizOaAnnouncement entity, SecurityUserInfo user) {
        int version = entity.getPublishVersion() == null ? 0 : entity.getPublishVersion();
        BizOaAnnouncementRead read = readMapper.selectOne(Wrappers.<BizOaAnnouncementRead>lambdaQuery()
                .eq(BizOaAnnouncementRead::getAnnouncementId, entity.getAnnouncementId())
                .eq(BizOaAnnouncementRead::getPublishVersion, version)
                .eq(BizOaAnnouncementRead::getUserId, user.getUserId()));
        Date now = new Date();
        if (read == null) {
            read = new BizOaAnnouncementRead();
            read.setId(IdUtil.getSnowflakeNextId());
            read.setAnnouncementId(entity.getAnnouncementId());
            read.setPublishVersion(version);
            read.setUserId(user.getUserId());
            read.setRealName(user.getRealName());
            read.setTenantId(user.getTenantId());
            read.setCreateBy(user.getUserId());
            read.setUpdateBy(user.getUserId());
            read.setCreateTime(now);
            read.setUpdateTime(now);
            read.setDeleteFlag(0);
            read.setReadFlag(Boolean.TRUE);
            read.setReadTime(now);
            read.setFirstReadTime(now);
            readMapper.insert(read);
        } else {
            // 重复打开只更新最后阅读时间
            read.setReadFlag(Boolean.TRUE);
            read.setReadTime(now);
            read.setUpdateTime(now);
            readMapper.updateById(read);
        }
    }

    /**
     * 展开接收人并写入当前发布版本快照，返回接收人ID集合
     */
    private List<Long> expandRecipients(BizOaAnnouncement entity, SecurityUserInfo user) {
        Map<Long, SysUser> users = new LinkedHashMap<>();
        Map<Long, String> sourceTypes = new java.util.HashMap<>();
        if (Objects.equals(entity.getScopeType(), AnnouncementScopeTypeEnum.ALL.getValue())) {
            for (SysUser userItem : announcementMapper.selectAllOrgUsers(entity.getOrgId())) {
                if (userItem.getUserId() != null) {
                    users.put(userItem.getUserId(), userItem);
                    sourceTypes.put(userItem.getUserId(), "ALL");
                }
            }
        } else {
            List<BizOaAnnouncementScope> scopeList = scopeMapper.selectByAnnouncementVersion(
                    entity.getAnnouncementId(), 0);
            if (CollUtil.isNotEmpty(scopeList)) {
                List<Long> deptIds = scopeList.stream()
                        .filter(s -> Objects.equals(s.getScopeType(), AnnouncementScopeTypeEnum.DEPT.getValue()))
                        .map(BizOaAnnouncementScope::getTargetId).distinct().collect(Collectors.toList());
                List<Long> userIds = scopeList.stream()
                        .filter(s -> Objects.equals(s.getScopeType(), AnnouncementScopeTypeEnum.USER.getValue()))
                        .map(BizOaAnnouncementScope::getTargetId).distinct().collect(Collectors.toList());
                List<Long> roleIds = scopeList.stream()
                        .filter(s -> Objects.equals(s.getScopeType(), AnnouncementScopeTypeEnum.ROLE.getValue()))
                        .map(BizOaAnnouncementScope::getTargetId).distinct().collect(Collectors.toList());
                if (CollUtil.isNotEmpty(deptIds)) {
                    announcementMapper.selectUsersByDeptIds(deptIds, entity.getOrgId())
                            .forEach(u -> {
                                users.putIfAbsent(u.getUserId(), u);
                                sourceTypes.putIfAbsent(u.getUserId(), "DEPT");
                            });
                }
                if (CollUtil.isNotEmpty(userIds)) {
                    announcementMapper.selectUsersByUserIds(userIds, entity.getOrgId())
                            .forEach(u -> {
                                users.putIfAbsent(u.getUserId(), u);
                                sourceTypes.putIfAbsent(u.getUserId(), "USER");
                            });
                }
                if (CollUtil.isNotEmpty(roleIds)) {
                    announcementMapper.selectUsersByRoleIds(roleIds, user.getTenantId(), entity.getOrgId())
                            .forEach(u -> {
                                users.putIfAbsent(u.getUserId(), u);
                                sourceTypes.putIfAbsent(u.getUserId(), "ROLE");
                            });
                }
            }
        }
        if (users.isEmpty()) {
            throw new ServiceException(OaAnnouncementErrorCode.SCOPE_RECIPIENT_EMPTY);
        }
        int version = entity.getPublishVersion() == null ? 0 : entity.getPublishVersion();
        Date now = new Date();
        List<BizOaAnnouncementRead> list = users.values().stream()
                .filter(u -> u.getUserId() != null)
                .map(u -> {
                    BizOaAnnouncementRead read = new BizOaAnnouncementRead();
                    read.setId(IdUtil.getSnowflakeNextId());
                    read.setAnnouncementId(entity.getAnnouncementId());
                    read.setPublishVersion(version);
                    read.setUserId(u.getUserId());
                    read.setRealName(u.getRealName());
                    read.setSourceType(sourceTypes.get(u.getUserId()));
                    read.setReadFlag(Boolean.FALSE);
                    read.setConfirmFlag(Boolean.FALSE);
                    read.setDeleteFlag(0);
                    read.setTenantId(user.getTenantId());
                    read.setCreateBy(user.getUserId());
                    read.setUpdateBy(user.getUserId());
                    read.setCreateTime(now);
                    read.setUpdateTime(now);
                    return read;
                }).collect(Collectors.toList());
        readMapper.batchInsert(list);
        return list.stream().map(BizOaAnnouncementRead::getUserId).distinct().collect(Collectors.toList());
    }

    /**
     * 发布成功后为接收人写入系统通知消息（失败不影响发布，由消息中心可靠投递）
     */
    private void sendPushMessage(BizOaAnnouncement entity, SecurityUserInfo user, List<Long> recipientIds) {
        if (CollUtil.isEmpty(recipientIds)) {
            return;
        }
        try {
            // 普通信息：仅进入消息中心（持久化）
            MessagePushParam pushParam = new MessagePushParam(recipientIds, user.getTenantId(), user.getOrgId());
            pushParam.setPushType(MessagePushEnum.OTHER_PUSH.getKey());
            pushParam.setBodyParam(new MessageBodyParam(new Object[]{entity.getTitle()}));
            pushParam.addMessageJump(entity.getAnnouncementId(), BizSourceBillTypeEnum.ANNOUNCEMENT,
                    entity.getTitle(), user.getUserId());
            MessagePushUtil.syncPushMessage(MessageKeyEnum.ANNOUNCEMENT_PUSH_MSG, pushParam);
            // 重要/紧急/要求已知晓：额外展示一次右下角轻提示（不持久化，前端N秒后自动关闭）
//            boolean needTip = Boolean.TRUE.equals(entity.getIsReadConfirm())
//                    || (entity.getAnnounceLevel() != null
//                    && entity.getAnnounceLevel() >= AnnouncementLevelEnum.IMPORTANT.getValue());
//            if (needTip) {
//                MessagePushParam tipParam = new MessagePushParam(recipientIds, user.getTenantId(), user.getOrgId());
//                tipParam.setPushType(MessagePushEnum.CHAT_PUSH.getKey());
//                tipParam.setBodyParam(new MessageBodyParam(new Object[]{entity.getTitle()}));
//                tipParam.addMessageJump(entity.getAnnouncementId(), BizSourceBillTypeEnum.ANNOUNCEMENT,
//                        entity.getNoticeCode(), user.getUserId());
//                MessagePushUtil.syncPushMessage(MessageKeyEnum.ANNOUNCEMENT_PUSH_MSG, tipParam);
//            }
        } catch (Exception e) {
            // 消息发送失败：发布不回滚，交由消息中心重试/记录
            log.error("通知公告消息发送失败，公告ID：{}", entity.getAnnouncementId(), e);
        }
    }
}
