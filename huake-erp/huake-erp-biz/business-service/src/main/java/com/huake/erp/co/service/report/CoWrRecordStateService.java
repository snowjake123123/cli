package com.huake.erp.co.service.report;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.dao.report.CoWrRecordActivityMapper;
import com.huake.erp.co.dao.report.CoWrRecordMapper;
import com.huake.erp.co.dao.report.CoWrRecordRecipientMapper;
import com.huake.erp.co.dao.report.CoWrRecordVersionMapper;
import com.huake.erp.co.dao.report.CoWrRuleMapper;
import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.co.entity.report.CoWrRecordActivity;
import com.huake.erp.co.entity.report.CoWrRecordRecipient;
import com.huake.erp.co.entity.report.CoWrRecordVersion;
import com.huake.erp.co.entity.report.CoWrRule;
import com.huake.erp.co.enums.report.ActivityTypeEnum;
import com.huake.erp.co.enums.report.IdentityEnum;
import com.huake.erp.co.enums.report.LogObjectTypeEnum;
import com.huake.erp.co.enums.report.RecordStatusEnum;
import com.huake.erp.co.enums.report.VersionStatusEnum;
import com.huake.erp.co.vo.req.report.CoWrRecordReturnReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordReviewReqVo;
import com.huake.erp.co.vo.req.report.CoWrRecordUnarchiveReqVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 工作报告中心-报告状态流转服务
 * <p>
 * 负责撤回、退回、审阅、归档、解除归档与审阅完成的即时补归档；
 * 审阅采用行级 CAS 保证幂等，责任审阅人全部完成即进入已审阅。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Slf4j
@Service
public class CoWrRecordStateService extends ServiceImpl<CoWrRecordMapper, CoWrRecord> {

    /**
     * 退回原因最大长度
     */
    private static final int RETURN_REASON_MAX_LENGTH = 100;

    /**
     * 审阅意见最大长度
     */
    private static final int REVIEW_OPINION_MAX_LENGTH = 100;

    /**
     * 默认审阅意见
     */
    private static final String DEFAULT_REVIEW_OPINION = "已审阅";

    /**
     * 系统操作人名称
     */
    private static final String SYSTEM_OPERATOR = "系统";

    @Resource
    private CoWrRecordVersionMapper coWrRecordVersionMapper;

    @Resource
    private CoWrRecordRecipientMapper coWrRecordRecipientMapper;

    @Resource
    private CoWrRecordActivityMapper coWrRecordActivityMapper;

    @Resource
    private CoWrRuleMapper coWrRuleMapper;

    @Resource
    private CoWrLogService coWrLogService;

    /**
     * 撤回（本人 + 已提交，不校验已读）
     *
     * @param recordId 报告ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> withdraw(Long recordId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecord record = requireRecord(recordId);
        if (!Objects.equals(simpleUser.getUserId(), record.getReporterId())) {
            throw new ServiceException(WrErrorCode.WR_ONLY_REPORTER);
        }
        if (!Objects.equals(record.getStatus(), RecordStatusEnum.SUBMITTED.getCode())) {
            throw new ServiceException(WrErrorCode.WR_STATUS_NOT_ALLOW);
        }
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(recordId);
        record.setStatus(RecordStatusEnum.DRAFT.getCode());
        record.setRevisionCount(record.getRevisionCount() == null ? 1 : record.getRevisionCount() + 1);
        updateById(record);
        if (latest != null) {
            latest.setVersionStatus(VersionStatusEnum.WITHDRAWN.getCode());
            coWrRecordVersionMapper.updateById(latest);
        }
        copyLatestContentToDraft(record);
        insertActivity(record, latest == null ? null : latest.getVersionId(), ActivityTypeEnum.WITHDRAW,
                null, null, null);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 退回（仅责任审阅人，允许汇报人兼任审阅人时退回自己的报告）
     *
     * @param reqVo 退回参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> returnBack(CoWrRecordReturnReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecord record = requireRecord(reqVo.getRecordId());
        if (!Objects.equals(record.getStatus(), RecordStatusEnum.SUBMITTED.getCode())) {
            throw new ServiceException(WrErrorCode.WR_STATUS_NOT_ALLOW);
        }
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(reqVo.getRecordId());
        CoWrRecordRecipient recipient = findReviewer(latest == null ? null : latest.getVersionId(), simpleUser.getUserId());
        if (recipient == null) {
            throw new ServiceException(WrErrorCode.WR_ONLY_REVIEWER);
        }
        // 已审阅的审阅人不能再退回，避免审阅通过后反悔把已审阅报告打回
        if (Boolean.TRUE.equals(recipient.getReviewFlag())) {
            throw new ServiceException(WrErrorCode.WR_ALREADY_REVIEWED);
        }
        if (CharSequenceUtil.isBlank(reqVo.getReason()) || reqVo.getReason().length() > RETURN_REASON_MAX_LENGTH) {
            throw new ServiceException(WrErrorCode.WR_RETURN_REASON_INVALID);
        }
        record.setStatus(RecordStatusEnum.RETURNED.getCode());
        updateById(record);
        latest.setVersionStatus(VersionStatusEnum.RETURNED.getCode());
        coWrRecordVersionMapper.updateById(latest);
        copyLatestContentToDraft(record);
        CoWrRecordActivity activity = insertActivity(record, latest.getVersionId(), ActivityTypeEnum.RETURN_BACK,
                reqVo.getReason(), reqVo.getReason(), null);
        // 退回也代表审阅人已处理：登记审阅状态，否则关联项的审阅状态仍显示未审阅
        coWrRecordRecipientMapper.updateReviewFlag(recipient.getRecipientId(), activity.getActivityId());
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 审阅（仅责任审阅人，允许汇报人兼任）
     *
     * @param reqVo 审阅参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> review(CoWrRecordReviewReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecord record = requireRecord(reqVo.getRecordId());
        if (!Objects.equals(record.getStatus(), RecordStatusEnum.SUBMITTED.getCode())) {
            throw new ServiceException(WrErrorCode.WR_STATUS_NOT_ALLOW);
        }
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(reqVo.getRecordId());
        if (latest == null) {
            throw new ServiceException(WrErrorCode.WR_ONLY_REVIEWER);
        }
        CoWrRecordRecipient recipient = findReviewer(latest.getVersionId(), simpleUser.getUserId());
        if (recipient == null) {
            throw new ServiceException(WrErrorCode.WR_ONLY_REVIEWER);
        }
        if (Boolean.TRUE.equals(recipient.getReviewFlag())) {
            // CAS 幂等：已审阅直接返回
            return BaseResult.ofSuccess(Boolean.TRUE);
        }
        if (CharSequenceUtil.isNotBlank(reqVo.getOpinion()) && reqVo.getOpinion().length() > REVIEW_OPINION_MAX_LENGTH) {
            throw new ServiceException(WrErrorCode.WR_REVIEW_OPINION_TOO_LONG);
        }
        String opinion = CharSequenceUtil.isBlank(reqVo.getOpinion()) ? DEFAULT_REVIEW_OPINION : reqVo.getOpinion();
        CoWrRecordActivity activity = insertActivity(record, latest.getVersionId(), ActivityTypeEnum.REVIEW,
                opinion, null, null);
        completeReview(record, latest, recipient, activity.getActivityId());
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 归档（状态 ∈ {已提交, 已审阅}）
     *
     * @param recordId 报告ID
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> archive(Long recordId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecord record = requireRecord(recordId);
        if (!canArchiveStatus(record.getStatus())) {
            throw new ServiceException(WrErrorCode.WR_STATUS_NOT_ALLOW);
        }
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(recordId);
        doArchive(record, simpleUser.getUserId(), simpleUser.getRealName(), latest);
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 解除归档（原因必填，回退归档前状态）
     *
     * @param reqVo 解除归档参数
     * @return 是否成功
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> unarchive(CoWrRecordUnarchiveReqVo reqVo) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecord record = requireRecord(reqVo.getRecordId());
        if (!Objects.equals(record.getStatus(), RecordStatusEnum.ARCHIVED.getCode())) {
            throw new ServiceException(WrErrorCode.WR_STATUS_NOT_ALLOW);
        }
        if (CharSequenceUtil.isBlank(reqVo.getReason())) {
            throw new ServiceException(WrErrorCode.WR_UNARCHIVE_REASON_REQUIRED);
        }
        Integer backStatus = record.getArchivedFromStatus() == null
                ? RecordStatusEnum.REVIEWED.getCode() : record.getArchivedFromStatus();
        record.setStatus(backStatus);
        record.setUnarchiveBy(simpleUser.getUserId());
        record.setUnarchiveName(simpleUser.getRealName());
        record.setUnarchiveTime(new Date());
        record.setUnarchiveReason(reqVo.getReason());
        updateById(record);
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(reqVo.getRecordId());
        insertActivity(record, latest == null ? null : latest.getVersionId(), ActivityTypeEnum.UNARCHIVE,
                null, reqVo.getReason(), null);
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), record.getRecordId(), record.getTitle(), "解除归档", reqVo.getReason());
        return BaseResult.ofSuccess(Boolean.TRUE);
    }

    /**
     * 审阅完成时即时补归档（幂等键 = 记录 + 目标归档状态）
     *
     * @param recordId 报告ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void onReviewCompleted(Long recordId) {
        CoWrRecord record = baseMapper.selectById(recordId);
        if (record == null || !Objects.equals(record.getStatus(), RecordStatusEnum.REVIEWED.getCode())) {
            return;
        }
        if (JHLongUtil.isNullOrZero(record.getRuleId())) {
            return;
        }
        CoWrRule rule = coWrRuleMapper.selectById(record.getRuleId());
        if (rule == null || rule.getAutoArchiveDays() == null) {
            return;
        }
        // 仅 0 天需要即时补归档；N>0 交由定时任务处理
        if (rule.getAutoArchiveDays() > 0) {
            return;
        }
        // 幂等：已存在归档动态则跳过
        Long archivedCount = coWrRecordActivityMapper.selectCount(new LambdaQueryWrapper<CoWrRecordActivity>()
                .eq(CoWrRecordActivity::getRecordId, recordId)
                .eq(CoWrRecordActivity::getActivityType, ActivityTypeEnum.ARCHIVE.getCode()));
        if (archivedCount != null && archivedCount > 0) {
            return;
        }
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(recordId);
        doArchive(record, null, SYSTEM_OPERATOR, latest);
    }

    /**
     * 评论视同完成审阅（由动态服务在评论后调用）
     *
     * @param record     报告
     * @param versionId  版本ID
     * @param operatorId 操作人ID
     * @param activityId 评论动态ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void markReviewedByActivity(CoWrRecord record, Long versionId, Long operatorId, Long activityId) {
        if (record == null || JHLongUtil.isNullOrZero(versionId) || JHLongUtil.isNullOrZero(operatorId)) {
            return;
        }
        if (!Objects.equals(record.getStatus(), RecordStatusEnum.SUBMITTED.getCode())) {
            return;
        }
        CoWrRecordRecipient recipient = findReviewer(versionId, operatorId);
        if (recipient == null || Boolean.TRUE.equals(recipient.getReviewFlag())) {
            return;
        }
        CoWrRecordVersion version = coWrRecordVersionMapper.selectById(versionId);
        if (version == null) {
            return;
        }
        completeReview(record, version, recipient, activityId);
    }

    /**
     * 完成一次审阅计数并在全部完成时置为已审阅
     *
     * @param record      报告
     * @param version     版本
     * @param recipient   收件人
     * @param activityId  审阅动态ID
     */
    private void completeReview(CoWrRecord record, CoWrRecordVersion version,
                                CoWrRecordRecipient recipient, Long activityId) {
        int updated = coWrRecordRecipientMapper.updateReviewFlag(recipient.getRecipientId(), activityId);
        if (updated == 0) {
            return;
        }
        int done = (version.getReviewDone() == null ? 0 : version.getReviewDone()) + 1;
        version.setReviewDone(done);
        coWrRecordVersionMapper.updateById(version);
        int total = version.getReviewTotal() == null ? 0 : version.getReviewTotal();
        if (done >= total) {
            record.setStatus(RecordStatusEnum.REVIEWED.getCode());
            updateById(record);
            onReviewCompleted(record.getRecordId());
        }
    }

    /**
     * 执行归档（更新状态、版本状态、动态与日志）
     *
     * @param record       报告
     * @param operatorId   操作人ID
     * @param operatorName 操作人姓名
     * @param version      最新版本
     */
    private void doArchive(CoWrRecord record, Long operatorId, String operatorName, CoWrRecordVersion version) {
        record.setArchivedFromStatus(record.getStatus());
        record.setStatus(RecordStatusEnum.ARCHIVED.getCode());
        record.setArchiveBy(operatorId);
        record.setArchiveName(operatorName);
        record.setArchiveTime(new Date());
        updateById(record);
        if (version != null) {
            version.setVersionStatus(VersionStatusEnum.ARCHIVED.getCode());
            coWrRecordVersionMapper.updateById(version);
        }
        insertActivity(record, version == null ? null : version.getVersionId(), ActivityTypeEnum.ARCHIVE,
                null, null, null);
        coWrLogService.record(LogObjectTypeEnum.RECORD.getCode(), record.getRecordId(), record.getTitle(), "归档", null);
    }

    /**
     * 将最新版本内容复制为草稿工作副本
     *
     * @param record 报告
     */
    private void copyLatestContentToDraft(CoWrRecord record) {
        CoWrRecordVersion latest = coWrRecordVersionMapper.selectLatest(record.getRecordId());
        if (latest == null || CharSequenceUtil.isBlank(latest.getContentJson())) {
            return;
        }
        CoWrRecordVersion draft = coWrRecordVersionMapper.selectOne(new LambdaQueryWrapper<CoWrRecordVersion>()
                .eq(CoWrRecordVersion::getRecordId, record.getRecordId())
                .eq(CoWrRecordVersion::getVersionNo, 0));
        if (draft == null) {
            draft = new CoWrRecordVersion();
            draft.setRecordId(record.getRecordId());
            draft.setOrgId(record.getOrgId());
            draft.setVersionNo(0);
            draft.setContentJson(latest.getContentJson());
            coWrRecordVersionMapper.insert(draft);
        } else {
            draft.setContentJson(latest.getContentJson());
            coWrRecordVersionMapper.updateById(draft);
        }
    }

    /**
     * 写入报告动态
     *
     * @param record      报告
     * @param versionId   版本ID
     * @param type        动态类型
     * @param content     内容
     * @param reason      原因
     * @param clientToken 幂等令牌
     * @return 动态
     */
    private CoWrRecordActivity insertActivity(CoWrRecord record, Long versionId, ActivityTypeEnum type,
                                              String content, String reason, String clientToken) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        CoWrRecordActivity activity = new CoWrRecordActivity();
        activity.setRecordId(record.getRecordId());
        activity.setVersionId(versionId);
        activity.setOrgId(record.getOrgId());
        activity.setActivityType(type.getCode());
        activity.setOperatorId(simpleUser == null ? null : simpleUser.getUserId());
        activity.setOperatorName(simpleUser == null ? null : simpleUser.getRealName());
        activity.setContent(content);
        activity.setReason(reason);
        activity.setClientToken(clientToken);
        coWrRecordActivityMapper.insert(activity);
        return activity;
    }

    /**
     * 查询责任审阅人收件人
     *
     * @param versionId 版本ID
     * @param userId    用户ID
     * @return 收件人，无则 null
     */
    private CoWrRecordRecipient findReviewer(Long versionId, Long userId) {
        if (JHLongUtil.isNullOrZero(versionId) || JHLongUtil.isNullOrZero(userId)) {
            return null;
        }
        List<CoWrRecordRecipient> recipients = coWrRecordRecipientMapper.selectByVersionId(versionId);
        if (CollUtil.isEmpty(recipients)) {
            return null;
        }
        for (CoWrRecordRecipient recipient : recipients) {
            if (Objects.equals(recipient.getIdentity(), IdentityEnum.REVIEWER.getCode())
                    && Objects.equals(recipient.getUserId(), userId)) {
                return recipient;
            }
        }
        return null;
    }

    /**
     * 判断状态是否允许归档
     *
     * @param status 状态
     * @return true-已提交或已审阅
     */
    private boolean canArchiveStatus(Integer status) {
        return Objects.equals(status, RecordStatusEnum.SUBMITTED.getCode())
                || Objects.equals(status, RecordStatusEnum.REVIEWED.getCode());
    }

    /**
     * 加载报告并校验存在
     *
     * @param recordId 报告ID
     * @return 报告
     */
    private CoWrRecord requireRecord(Long recordId) {
        CoWrRecord record = baseMapper.selectById(recordId);
        if (record == null) {
            throw new ServiceException(CommonErrorCode.ORDER_PARAM_DETAIL_ERROR, "报告不存在");
        }
        return record;
    }
}
