package com.huake.erp.hr.service.attendance;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmPreviewSessionDto;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 考勤确认预览身份、当前修订及提交互斥管理。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Service
public class HrAttConfirmPreviewSessionService {
    private static final int TTL_SECONDS = 1800;
    private static final String PREFIX = "hr:att:confirm:preview:";

    @Resource
    private HrAttConfirmMapper confirmMapper;

    /**
     * 新建固定有效期的预览会话，分页不重新生成身份。
     */
    public void create(String previewId, HrAttConfirmPreviewSessionDto session) {
        session.setExpiresAt(System.currentTimeMillis() + TTL_SECONDS * 1000L);
        RedisUtil.strSet(PREFIX + previewId, JSON.toJSONString(session), TTL_SECONDS);
    }

    /**
     * 读取会话并复核租户、组织、操作者及绝对有效期。
     */
    public HrAttConfirmPreviewSessionDto load(String previewId, SimpleUserInfo simpleUser) {
        String raw = RedisUtil.strGet(PREFIX + previewId);
        if (raw == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_EXPIRED);
        }
        HrAttConfirmPreviewSessionDto session = JSON.parseObject(raw, HrAttConfirmPreviewSessionDto.class);
        if (!Objects.equals(session.getTenantId(), simpleUser.getTenantId())
                || !Objects.equals(session.getOrgId(), simpleUser.getOrgId())
                || !Objects.equals(session.getOperatorId(), simpleUser.getUserId())
                || session.getExpiresAt() == null || session.getExpiresAt() <= System.currentTimeMillis()) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_EXPIRED);
        }
        return session;
    }

    /**
     * 已创建确认单的会话不再允许修改预览底稿。
     */
    public void requireEditable(String previewId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        load(previewId, simpleUser);
        if (confirmMapper.selectConfirmByRequest(previewId, simpleUser.getOrgId()) != null) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED);
        }
    }

    /**
     * 切换当前修订；调用方持有会话锁，旧令牌立即失去当前版本资格。
     */
    public void setRevision(String previewId, String revisionToken) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttConfirmPreviewSessionDto session = load(previewId, simpleUser);
        session.setRevisionToken(revisionToken);
        long remaining = session.getExpiresAt() - System.currentTimeMillis();
        if (remaining <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_EXPIRED);
        }
        RedisUtil.strSet(PREFIX + previewId, JSON.toJSONString(session), Math.max(1, remaining / 1000));
    }

    /**
     * 导入、恢复和最终提交共用互斥锁，防止恢复与提交交错应用旧修订。
     */
    public Long lock(String previewId) {
        Long value = IdWorker.getId();
        if (!Boolean.TRUE.equals(RedisUtil.tryLock(PREFIX + "submit:" + previewId, value, TTL_SECONDS, TimeUnit.SECONDS))) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_SUBMIT_BUSY);
        }
        return value;
    }

    /**
     * 仅释放当前持有者的预览锁。
     */
    public void unlock(String previewId, Long value) {
        RedisUtil.unlock(PREFIX + "submit:" + previewId, value);
    }
}
