package com.huake.erp.co.service.report;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.report.CoWrRecordActivityMapper;
import com.huake.erp.co.dao.report.CoWrRecordMapper;
import com.huake.erp.co.dao.report.CoWrRecordRecipientMapper;
import com.huake.erp.co.dao.report.CoWrRecordVersionMapper;
import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.co.entity.report.CoWrRecordActivity;
import com.huake.erp.co.entity.report.CoWrRecordRecipient;
import com.huake.erp.co.entity.report.CoWrRecordVersion;
import com.huake.erp.co.enums.report.ActivityTypeEnum;
import com.huake.erp.co.enums.report.IdentityEnum;
import com.huake.erp.co.enums.report.LogObjectTypeEnum;
import com.huake.erp.co.service.report.perm.RecordVisibilityService;
import com.huake.erp.co.vo.req.report.CoWrRecordAttachmentReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordCommentReqVo;
import com.huake.erp.co.vo.resp.report.CoWrActivityRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecordAttachmentRespVo;
import com.huake.erp.co.vo.resp.report.CoWrRecipientRespVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.SysFileRelatedService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysFile;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 工作报告中心-报告动态/收件人/评论/已读/附件服务
 * <p>
 * 负责版本动态时间线、收件人展示、评论（幂等）、打开即登记已读与附件关联；
 * 责任审阅人首次发表评论视同完成审阅。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Service
public class CoWrRecordActivityService extends ServiceImpl<CoWrRecordActivityMapper, CoWrRecordActivity> {

    /**
     * 评论最大长度
     */
    private static final int COMMENT_MAX_LENGTH = 2000;

    @Resource
    private CoWrRecordMapper coWrRecordMapper;

    @Resource
    private CoWrRecordVersionMapper coWrRecordVersionMapper;

    @Resource
    private CoWrRecordRecipientMapper coWrRecordRecipientMapper;

    @Resource
    private RecordVisibilityService recordVisibilityService;

    @Resource
    private CoWrRecordStateService coWrRecordStateService;

    @Resource
    private CoWrRecordSubmitService coWrRecordSubmitService;

    @Resource
    private CoWrLogService coWrLogService;

    @Resource
    private SysFileService sysFileService;

    @Resource
    private SysFileRelatedService sysFileRelatedService;

    /**
     * 动态时间线
     *
     * @param recordId  报告ID
     * @param versionId 版本ID（可空）
     * @return 动态列表
     */
    public BaseResult<List<CoWrActivityRespVo>> timeline(Long recordId, Long versionId) {
        List<CoWrActivityRespVo> list = baseMapper.selectTimeline(recordId, versionId);
        if (CollUtil.isNotEmpty(list)) {
            // 草稿预览已读会记在草稿版本、提交后再次打开又记在新版本，同一人可能出现多条已读动态，
            // 时间线按人合并为一条，保留最早一次
            Set<Long> readOperators = new HashSet<>();
            list.removeIf(vo -> Objects.equals(vo.getActivityType(), ActivityTypeEnum.READ.getCode())
                    && !readOperators.add(vo.getOperatorId()));
        }
        if (CollUtil.isNotEmpty(list)) {
            for (CoWrActivityRespVo vo : list) {
                ActivityTypeEnum type = ActivityTypeEnum.of(vo.getActivityType());
                vo.setActivityTypeName(type == null ? null : type.getDesc());
                // 前端动态/评论树形展示字段：评论=2，其余动态=1
                vo.setId(vo.getActivityId());
                vo.setCreateBy(vo.getOperatorId());
                vo.setCommentType(Objects.equals(vo.getActivityType(), ActivityTypeEnum.COMMENT.getCode()) ? 2 : 1);
            }
        }
        return BaseResult.ofSuccess(list);
    }

    /**
     * 收件人列表
     *
     * @param versionId 版本ID
     * @return 收件人列表
     */
    public BaseResult<List<CoWrRecipientRespVo>> recipients(Long versionId) {
        if (JHLongUtil.isNullOrZero(versionId)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        List<CoWrRecipientRespVo> list = coWrRecordRecipientMapper.selectRespByVersionId(versionId);
        if (CollUtil.isEmpty(list)) {
            // 草稿尚未落库收件人，按当前规则实时预览；已提交版本仍使用冻结数据
            list = coWrRecordSubmitService.previewDraftRecipients(versionId);
            // 草稿的已读记录在阅读动态中，按其回填阅读状态与首次阅读时间
            fillDraftReadState(versionId, list);
        }
        if (CollUtil.isNotEmpty(list)) {
            for (CoWrRecipientRespVo vo : list) {
                IdentityEnum identity = IdentityEnum.of(vo.getIdentity());
                vo.setIdentityName(identity == null ? null : identity.getDesc());
            }
        }
        return BaseResult.ofSuccess(list);
    }

    /**
     * 新增评论（幂等）
     *
     * @param reqVo 评论参数
     * @return 动态ID
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> comment(CoWrRecordCommentReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecord record = coWrRecordMapper.selectById(reqVo.getRecordId());
        if (record == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告不存在");
        }
        if (!recordVisibilityService.canView(record, simpleUser)) {
            throw new ServiceException(WrErrorCode.WR_NO_VIEW_PERMISSION);
        }
        if (CharSequenceUtil.isBlank(reqVo.getContent())
                || reqVo.getContent().length() > COMMENT_MAX_LENGTH) {
            throw new ServiceException(WrErrorCode.WR_COMMENT_LENGTH_INVALID);
        }
        Long versionId = resolveVersionId(record, reqVo.getVersionId());
        // 幂等：同一操作人同一令牌仅一次
        if (CharSequenceUtil.isNotBlank(reqVo.getClientToken())) {
            Long count = baseMapper.countByToken(record.getRecordId(), versionId,
                    simpleUser.getUserId(), reqVo.getClientToken());
            if (count != null && count > 0) {
                return BaseResult.ofSuccess(null);
            }
        }
        CoWrRecordActivity activity = new CoWrRecordActivity();
        activity.setRecordId(record.getRecordId());
        activity.setVersionId(versionId);
        activity.setOrgId(record.getOrgId());
        activity.setActivityType(ActivityTypeEnum.COMMENT.getCode());
        activity.setParentId(reqVo.getParentId());
        activity.setOperatorId(simpleUser.getUserId());
        activity.setOperatorName(simpleUser.getRealName());
        activity.setContent(reqVo.getContent());
        activity.setClientToken(reqVo.getClientToken());
        save(activity);
        // 责任审阅人首次发表评论视同完成审阅
        coWrRecordStateService.markReviewedByActivity(record, versionId, simpleUser.getUserId(), activity.getActivityId());
        return BaseResult.ofSuccess(activity.getActivityId());
    }

    /**
     * 删除评论（仅本人可删，级联删除子评论）
     *
     * @param activityId 评论ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> deleteComment(Long activityId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecordActivity activity = getById(activityId);
        if (activity == null) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        if (!Objects.equals(simpleUser.getUserId(), activity.getOperatorId())) {
            throw new ServiceException(WrErrorCode.WR_ONLY_REPORTER, "仅本人可删除该评论");
        }
        // 级联删除子评论
        remove(new LambdaQueryWrapper<CoWrRecordActivity>()
                .eq(CoWrRecordActivity::getParentId, activityId));
        removeById(activityId);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 登记已读（同一版本同人仅一次；草稿版本以阅读动态记录）
     *
     * @param recordId 报告ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void markRead(Long recordId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (simpleUser == null || JHLongUtil.isNullOrZero(simpleUser.getUserId())) {
            return;
        }
        CoWrRecord record = coWrRecordMapper.selectById(recordId);
        if (record == null) {
            return;
        }
        Long versionId = resolveVersionId(record, null);
        if (JHLongUtil.isNullOrZero(versionId)) {
            return;
        }
        List<CoWrRecordRecipient> recipients = coWrRecordRecipientMapper.selectByVersionId(versionId);
        if (CollUtil.isEmpty(recipients)) {
            // 草稿版本未落库收件人：预览中的收件人打开详情时，以阅读动态记录已读
            markDraftRead(record, versionId, simpleUser);
            return;
        }
        for (CoWrRecordRecipient recipient : recipients) {
            if (!Objects.equals(recipient.getUserId(), simpleUser.getUserId())
                    || Boolean.TRUE.equals(recipient.getReadFlag())) {
                continue;
            }
            int updated = coWrRecordRecipientMapper.updateReadFlag(recipient.getRecipientId());
            if (updated > 0) {
                saveReadActivity(record, versionId, simpleUser);
            }
        }
    }

    /**
     * 草稿版本登记已读：以阅读动态记录（同人同版本仅一次），不写入收件人冻结快照
     *
     * @param record     报告
     * @param versionId  草稿版本ID
     * @param simpleUser 当前用户
     */
    private void markDraftRead(CoWrRecord record, Long versionId, SimpleUserInfo simpleUser) {
        // 仅预览中的收件人登记已读，与已提交版本「仅收件人登记已读」口径一致
        boolean previewed = coWrRecordSubmitService.previewDraftRecipients(versionId).stream()
                .anyMatch(vo -> Objects.equals(vo.getUserId(), simpleUser.getUserId()));
        if (!previewed) {
            return;
        }
        boolean alreadyRead = selectReadActivities(versionId).stream()
                .anyMatch(activity -> Objects.equals(activity.getOperatorId(), simpleUser.getUserId()));
        if (!alreadyRead) {
            saveReadActivity(record, versionId, simpleUser);
        }
    }

    /**
     * 按阅读动态回填草稿预览收件人的阅读状态与首次阅读时间
     *
     * @param versionId 草稿版本ID
     * @param list      预览收件人
     */
    private void fillDraftReadState(Long versionId, List<CoWrRecipientRespVo> list) {
        if (CollUtil.isEmpty(list)) {
            return;
        }
        Map<Long, Date> firstReadTimes = new HashMap<>();
        for (CoWrRecordActivity activity : selectReadActivities(versionId)) {
            firstReadTimes.putIfAbsent(activity.getOperatorId(), activity.getCreateTime());
        }
        for (CoWrRecipientRespVo vo : list) {
            Date firstReadTime = firstReadTimes.get(vo.getUserId());
            if (firstReadTime != null) {
                vo.setReadFlag(Boolean.TRUE);
                vo.setFirstReadTime(firstReadTime);
            }
        }
    }

    /**
     * 查询版本内的阅读动态（按创建时间升序，首条即首次阅读）
     *
     * @param versionId 版本ID
     * @return 阅读动态列表
     */
    private List<CoWrRecordActivity> selectReadActivities(Long versionId) {
        return list(new LambdaQueryWrapper<CoWrRecordActivity>()
                .eq(CoWrRecordActivity::getVersionId, versionId)
                .eq(CoWrRecordActivity::getActivityType, ActivityTypeEnum.READ.getCode())
                .orderByAsc(CoWrRecordActivity::getCreateTime));
    }

    /**
     * 写入阅读动态
     *
     * @param record     报告
     * @param versionId  版本ID
     * @param simpleUser 阅读人
     */
    private void saveReadActivity(CoWrRecord record, Long versionId, SimpleUserInfo simpleUser) {
        CoWrRecordActivity activity = new CoWrRecordActivity();
        activity.setRecordId(record.getRecordId());
        activity.setVersionId(versionId);
        activity.setOrgId(record.getOrgId());
        activity.setActivityType(ActivityTypeEnum.READ.getCode());
        activity.setOperatorId(simpleUser.getUserId());
        activity.setOperatorName(simpleUser.getRealName());
        save(activity);
    }

    /**
     * 新增附加附件
     *
     * @param reqVo 附件参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> addAttachment(CoWrRecordAttachmentReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecord record = coWrRecordMapper.selectById(reqVo.getRecordId());
        if (record == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告不存在");
        }
        if (!recordVisibilityService.canView(record, simpleUser)) {
            throw new ServiceException(WrErrorCode.WR_NO_VIEW_PERMISSION);
        }
        if (CollUtil.isEmpty(reqVo.getFileIds())) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        List<SysFile> files = sysFileService.selectFileByFileIds(reqVo.getFileIds());
        sysFileRelatedService.saveRelatedWithFile(files, FileObjTypeEnum.WORK_REPORT_RELATED_ATTACHMENT.getObjType(),
                record.getRecordId(), record.getTenantId(), record.getOrgId(), simpleUser.getUserId());
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), record.getRecordId(), record.getTitle(), "修改", "新增附件");
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 查询报告关联项附件
     *
     * @param recordId 报告ID
     * @return 附件列表
     */
    public BaseResult<List<CoWrRecordAttachmentRespVo>> attachments(Long recordId) {
        if (JHLongUtil.isNullOrZero(recordId)) {
            return BaseResult.ofSuccess(Collections.emptyList());
        }
        List<CoWrRecordAttachmentRespVo> list = coWrRecordMapper.selectRelatedAttachments(
                recordId, FileObjTypeEnum.WORK_REPORT_RELATED_ATTACHMENT.getObjType());
        return BaseResult.ofSuccess(list);
    }

    /**
     * 删除报告关联项附件
     *
     * @param reqVo 附件参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> deleteAttachment(CoWrRecordAttachmentReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecord record = coWrRecordMapper.selectById(reqVo.getRecordId());
        if (record == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告不存在");
        }
        if (!recordVisibilityService.canView(record, simpleUser)) {
            throw new ServiceException(WrErrorCode.WR_NO_VIEW_PERMISSION);
        }
        if (CollUtil.isEmpty(reqVo.getFileIds())) {
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        sysFileRelatedService.deleteRelatedByIds(reqVo.getFileIds(), record.getRecordId(),
                FileObjTypeEnum.WORK_REPORT_RELATED_ATTACHMENT.getObjType());
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), record.getRecordId(), record.getTitle(), "修改", "删除附件");
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 解析版本ID（优先入参，其次最新版本）
     *
     * @param record    报告
     * @param versionId 入参版本ID
     * @return 版本ID
     */
    private Long resolveVersionId(CoWrRecord record, Long versionId) {
        if (JHLongUtil.isNotNullOrZero(versionId)) {
            return versionId;
        }
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(record.getRecordId());
        return latest == null ? null : latest.getVersionId();
    }
}
