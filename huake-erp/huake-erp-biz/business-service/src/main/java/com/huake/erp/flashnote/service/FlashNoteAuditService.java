package com.huake.erp.flashnote.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.flashnote.dao.FlashNoteAuditLogMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.entity.FlashNoteAuditLog;
import com.huake.erp.flashnote.vo.resp.FlashNoteAuditResp;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;

/**
 * AI 云记操作留痕。写失败只记日志，不影响业务。
 *
 * @author kian
 * @since 2026-11-20
 */
@Slf4j
@Service
public class FlashNoteAuditService {
    private static final int LIST_LIMIT = 200;
    private static final String ACTION_VIEW = "VIEW";
    private static final String ACTION_LIVE_SESSION = "LIVE_SESSION";
    private static final String ACTION_SCOPED_SESSION = "LIVE_SESSION_V2";
    private static final int DETAIL_MAX = 1000;

    @Resource
    private FlashNoteAuditLogMapper auditLogMapper;

    /**
     * 当前用户的操作。
     *
     * @param noteId 云记
     * @param action 动作
     * @param detail 说明
     */
    public void record(Long noteId, String action, String detail) {
        FlashNotePermissionService.requireOrgUser();
        try {
            write(noteId, action, detail);
        } catch (RuntimeException e) {
            log.warn("AI 云记审计日志写入失败 noteId={} action={}：{}", noteId, action, e.getMessage());
        }
    }

    /** 与建单同事务写入，不吞掉失败。只保存幂等键摘要。 */
    void recordUpload(Long noteId, String doneKey) {
        write(noteId, "UPLOAD_DONE", DigestUtil.sha256Hex(doneKey));
    }

    /** 必须与业务变更共同提交的操作记录，写入异常交给调用方事务处理。 */
    public void write(Long noteId, String action, String detail) {
        FlashNoteAuditLog row = new FlashNoteAuditLog();
        row.setNoteId(noteId);
        row.setAction(action);
        row.setDetail(StrUtil.subPre(detail, DETAIL_MAX));
        row.setOperatorId(FlashNotePermissionService.operatorId(FlashNotePermissionService.requireOrgUser()));
        var user = SecurityUtil.getSimpleUser();
        row.setOperatorName(StrUtil.blankToDefault(user.getOriginalRealName(), user.getRealName()));
        auditLogMapper.insert(row);
    }

    /**
     * 先锁住业务账号，再读取已提交的上传回执。
     *
     * @param doneKey 上传幂等键
     * @return 已创建的云记 ID，无回执时为空
     */
    Long lockAndFindUpload(String doneKey) {
        var user = FlashNotePermissionService.requireOrgUser();
        if (auditLogMapper.lockUploader(user.getUserId(), user.getTenantId()) == null) {
            throw new ServiceException(FlashNoteErrorCode.USER_NOT_FOUND);
        }
        return completedUpload(doneKey);
    }

    /** 查找同一组织、操作人的已提交请求。 */
    Long completedUpload(String doneKey) {
        FlashNoteAuditLog row = auditLogMapper.selectOne(FlashNotePermissionService.<FlashNoteAuditLog>scopedChildren()
                .select(FlashNoteAuditLog::getNoteId).eq(FlashNoteAuditLog::getAction, "UPLOAD_DONE")
                .eq(FlashNoteAuditLog::getDetail, DigestUtil.sha256Hex(doneKey)).last("limit 1"));
        return row == null ? null : row.getNoteId();
    }

    /**
     * 记录云记对应的边录边转会话 ID（用于汇总边录边转积分，不新增表字段，操作记录列表不展示）。
     *
     * @param noteId      云记
     * @param recordingId 录音会话 ID
     */
    public void recordLiveSession(Long noteId, String recordingId) {
        String session = currentLiveSession(recordingId);
        if (session != null) {
            record(noteId, ACTION_SCOPED_SESSION, session);
        }
    }

    /**
     * 按当前业务账号计算实时转写会话。
     *
     * @param recordingId 客户端录音会话 ID
     * @return 用于积分查询的会话标识
     */
    static String currentLiveSession(String recordingId) {
        var user = FlashNotePermissionService.requireOrgUser();
        return scopedLiveSession(user.getTenantId(), user.getOrgId(), user.getUserId(), recordingId);
    }

    /** 取 160 位摘要；十六进制兼容积分查询的字母数字前缀，留足分段序号的位置。 */
    static String scopedLiveSession(Long tenantId, Long orgId, Long userId, String recordingId) {
        if (StrUtil.isBlank(recordingId)) {
            return null;
        }
        String identity = tenantId + ":" + orgId + ":" + userId + ":" + recordingId;
        return "fn-rec-" + DigestUtil.sha256Hex(identity).substring(0, 40);
    }

    /** 旧版录音与导入都可能标为 GLOBAL，只对有现场录音创建记录的云记回写会议时间。 */
    public boolean isRecording(Long noteId) {
        return auditLogMapper.exists(FlashNotePermissionService.<FlashNoteAuditLog>scopedChildren().eq(FlashNoteAuditLog::getNoteId, noteId)
                .eq(FlashNoteAuditLog::getAction, "CREATE").likeRight(FlashNoteAuditLog::getDetail, "创建 AI 云记："));
    }

    /**
     * 查询云记关联的边录边转会话 ID。
     *
     * @param noteId 云记
     * @return 会话 ID，未开启或未传返回 null
     */
    public String findLiveSession(Long noteId) {
        try {
            FlashNoteAuditLog row = auditLogMapper.selectOne(FlashNotePermissionService.<FlashNoteAuditLog>scopedChildren()
                    .eq(FlashNoteAuditLog::getNoteId, noteId)
                    .eq(FlashNoteAuditLog::getAction, ACTION_SCOPED_SESSION)
                    .orderByDesc(FlashNoteAuditLog::getId)
                    .last("limit 1"));
            return row == null ? null : StrUtil.trimToNull(row.getDetail());
        } catch (RuntimeException e) {
            log.warn("查询 AI 云记边录边转会话失败 noteId={}：{}", noteId, e.getMessage());
            return null;
        }
    }

    /**
     * 当前用户查看了某条云记：同一个人同一条云记每天只记一次。
     * 每打开一次详情都记的话，操作记录会被「查看」刷满，真正的操作反而找不到。
     *
     * @param noteId 云记
     */
    public void recordView(Long noteId) {
        try {
            Long operatorId = FlashNotePermissionService.operatorId(FlashNotePermissionService.requireOrgUser());
            boolean viewedToday = auditLogMapper.exists(FlashNotePermissionService.<FlashNoteAuditLog>scopedChildren()
                    .eq(FlashNoteAuditLog::getNoteId, noteId).eq(FlashNoteAuditLog::getAction, ACTION_VIEW)
                    .eq(FlashNoteAuditLog::getOperatorId, operatorId)
                    .ge(FlashNoteAuditLog::getCreateTime, DateUtil.beginOfDay(new Date())));
            if (!viewedToday) {
                record(noteId, ACTION_VIEW, "查看 AI 云记详情");
            }
        } catch (RuntimeException e) {
            log.warn("AI 云记查看记录写入失败 noteId={}：{}", noteId, e.getMessage());
        }
    }

    /**
     * 后台任务的操作（没有登录用户）。
     *
     * @param note   云记
     * @param action 动作
     * @param detail 说明
     */
    public void recordSystem(FlashNote note, String action, String detail) {
        try {
            auditLogMapper.insertSystemAudit(IdWorker.getId(), note.getNoteId(), action, StrUtil.subPre(detail, DETAIL_MAX),
                    note.getTenantId());
        } catch (RuntimeException e) {
            log.warn("AI 云记审计日志写入失败 noteId={} action={}：{}", note.getNoteId(), action, e.getMessage());
        }
    }

    /**
     * 一条云记的操作记录（调用方先确认有权查看这条云记）。
     *
     * @param noteId 云记
     * @return 记录，新的在前
     */
    public List<FlashNoteAuditResp> list(Long noteId) {
        LambdaQueryWrapper<FlashNoteAuditLog> wrapper = FlashNotePermissionService.scopedChildren();
        wrapper.eq(FlashNoteAuditLog::getNoteId, noteId);
        wrapper.notIn(FlashNoteAuditLog::getAction, ACTION_LIVE_SESSION, ACTION_SCOPED_SESSION, "UPLOAD_DONE");
        // create_time 只精确到秒，同一秒内按雪花 id 兜底
        wrapper.orderByDesc(FlashNoteAuditLog::getCreateTime).orderByDesc(FlashNoteAuditLog::getId);
        wrapper.last("limit " + LIST_LIMIT);
        return auditLogMapper.selectList(wrapper).stream().map(row -> {
            FlashNoteAuditResp item = new FlashNoteAuditResp();
            item.setId(row.getId());
            item.setNoteId(row.getNoteId());
            item.setAction(row.getAction());
            item.setOperatorId(row.getOperatorId());
            item.setOperatorName(row.getOperatorName());
            // 旧版本的解绑日志包含明文对象名，读取时也隐藏。
            item.setDetail("UNRELATE".equals(row.getAction()) && StrUtil.startWith(row.getDetail(), "取消关联：")
                    ? "取消关联" : row.getDetail());
            item.setCreateTime(row.getCreateTime() == null ? null : DateUtil.formatDateTime(row.getCreateTime()));
            return item;
        }).toList();
    }
}
