package com.huake.erp.system.service;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.dao.CrmFollowupSourceAccessMapper;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 原来源资源查看校验，摘要能力和 Web、APP 详情共用。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CrmFollowupSourceAccessService {

    private final CrmFollowupSourceAccessMapper mapper;
    private final SysRoleDataPermissionService permissionService;

    /**
     * 批量取得仍有效来源的查看能力，空范围不查询。
     *
     * @param ids 原来源主键集合
     * @param sourceType 3指导建议、4日程
     * @return 当前用户可查看的来源主键
     */
    public Set<Long> readable(List<Long> ids, Integer sourceType) {
        if (ids.isEmpty()) {
            return Set.of();
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Set<Long> users = new HashSet<>(permissionService.getCurrentUserAuthScopeUser(SecurityUtil.getUser(), null));
        users.add(user.getUserId());
        return new HashSet<>(sourceType == 3 ? mapper.readableGuides(ids, users, user.getOrgId())
                : mapper.readableSchedules(ids, users, user.getOrgId()));
    }

    /**
     * 详情入口硬校验，不能用客户摘要可见代替原来源授权。
     *
     * @param id 原来源主键
     * @param sourceType 3指导建议、4日程
     */
    public void requireReadable(Long id, Integer sourceType) {
        if (!readable(List.of(id), sourceType).contains(id)) {
            log.debug("拒绝来源详情访问，sourceType={}，sourceId={}", sourceType, id);
            throw new ServiceException(BusinessCenterErrorCode.NO_PERMISSION_TO_VIEW_THIS_DOCUMENT);
        }
    }
}
