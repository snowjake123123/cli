package com.huake.erp.co.service.report.perm;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.co.dao.report.CoWrRecordRecipientMapper;
import com.huake.erp.co.entity.report.CoWrRecord;
import com.huake.erp.co.entity.report.CoWrRecordRecipient;
import com.huake.erp.co.enums.report.RecordStatusEnum;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.api.feign.RemoteSysRoleDataPermissionService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 工作报告中心-报告可见性服务
 * <p>
 * 可见性依据：操作人=汇报人 ∨ 操作人在当前版本收件人集合 ∨ 汇报人落在当前用户角色数据权限用户集合。
 * 数据权限集合语义：空集=无权限、含 0=组织全部；本类统一返回实际用户ID集合，含 0 的语义由调用方按需处理。
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Service
public class RecordVisibilityService {

    @Resource
    private RemoteSysRoleDataPermissionService remoteSysRoleDataPermissionService;

    @Resource
    private CoWrRecordRecipientMapper coWrRecordRecipientMapper;

    /**
     * 获取当前用户角色数据权限用户集合
     *
     * @return 授权用户ID集合（空集表示无权限；可能包含 0 表示组织全部）
     */
    public List<Long> currentAuthUserIds() {
        BaseResult<Set<Long>> baseResult = remoteSysRoleDataPermissionService.getCurrentUserAuthScopeUserIds();
        if (baseResult == null || !baseResult.isSuccess() || CollUtil.isEmpty(baseResult.getData())) {
            return Collections.emptyList();
        }
        return new ArrayList<>(baseResult.getData());
    }

    /**
     * 判断操作人是否可见报告
     *
     * @param record     报告
     * @param simpleUser 当前登录人
     * @return true-可见
     */
    public boolean canView(CoWrRecord record, SimpleUserInfo simpleUser) {
        if (record == null || simpleUser == null || JHLongUtil.isNullOrZero(simpleUser.getUserId())) {
            return false;
        }
        Long userId = simpleUser.getUserId();
        // 操作人=汇报人
        if (Objects.equals(userId, record.getReporterId())) {
            return true;
        }
        // 草稿仅汇报人或创建人本人可见
        if (Objects.equals(record.getStatus(), RecordStatusEnum.DRAFT.getCode())) {
            return Objects.equals(userId, record.getCreateBy());
        }
        // 操作人在当前版本收件人集合
        if (isRecipient(record.getRecordId(), userId)) {
            return true;
        }
        // 汇报人落在角色数据权限集合
        List<Long> authUserIds = currentAuthUserIds();
        if (authUserIds.contains(0L)) {
            return true;
        }
        return authUserIds.contains(record.getReporterId());
    }

    /**
     * 判断操作人是否可见报告详情
     * <p>
     * 与列表口径保持一致：汇报人、当前版本收件人或角色数据权限范围内均可见。
     *
     * @param record     报告
     * @param simpleUser 当前登录人
     * @return true-可见详情
     */
    public boolean canViewDetail(CoWrRecord record, SimpleUserInfo simpleUser) {
        return canView(record, simpleUser);
    }

    /**
     * 例外权限命中判定（预留）
     * <p>
     * 例外权限走平台现有配置，接入点在 M4 补充；当前恒为不命中。
     *
     * @param record     报告
     * @param simpleUser 当前登录人
     * @return false-未命中例外权限
     */
    public boolean exceptPermissionHit(CoWrRecord record, SimpleUserInfo simpleUser) {
        return false;
    }

    /**
     * 判断用户是否为报告收件人（收件人表仅当前版本有效）
     *
     * @param recordId 报告ID
     * @param userId   用户ID
     * @return true-是收件人
     */
    private boolean isRecipient(Long recordId, Long userId) {
        if (JHLongUtil.isNullOrZero(recordId)) {
            return false;
        }
        Long count = coWrRecordRecipientMapper.selectCount(new LambdaQueryWrapper<CoWrRecordRecipient>()
                .eq(CoWrRecordRecipient::getRecordId, recordId)
                .eq(CoWrRecordRecipient::getUserId, userId));
        return count != null && count > 0;
    }
}
