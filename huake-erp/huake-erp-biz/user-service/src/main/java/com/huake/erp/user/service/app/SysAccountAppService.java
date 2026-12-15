package com.huake.erp.user.service.app;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.app.SysUserAppMapper;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.vo.req.app.SwitchAccountUserReqVo;
import com.huake.erp.user.vo.resp.app.SwitchAccountUserVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * APP端账号服务 - 切换账号（检查登录）
 * <p>
 * 参考 SysUserService.listSubordinate 的逻辑，支持分页和搜索
 * </p>
 *
 * @author codebuddy
 * @since 2026-05-15
 */
@Slf4j
@Service
public class SysAccountAppService {

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;
    @Resource
    private SysUserAppMapper sysUserAppMapper;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    /**
     * 分页查询当前用户授权范围内可切换的用户列表
     * <p>
     * 1. 获取当前用户（检查登录状态下使用原始用户）
     * 2. 根据角色数据权限获取授权范围内的用户ID集合
     * 3. 排除自身和系统制单
     * 4. 分页查询用户详情（姓名、英文名、部门、岗位、头像）
     * 5. keyword搜索范围限定为：姓名、英文名、部门、岗位
     * </p>
     *
     * @param reqVo 查询参数（含keyword、deptIds、postIds、分页）
     * @return 可切换用户分页列表
     */
    public BaseResult<Page<SwitchAccountUserVo>> getSwitchUsers(SwitchAccountUserReqVo reqVo) {
        SecurityUserInfo currentUser = SecurityUtil.getUser();

        // 记录当前登录人（切换后的用户），需要在结果中排除
        Long loginUserId = currentUser.getUserId();

        // 如果当前是检查登录状态，使用原始用户判断授权范围
        SecurityUserInfo authUser = currentUser;
        if (SecurityUtil.isCheckLoginUser() && currentUser.getOriginalUser() != null) {
            authUser = currentUser.getOriginalUser();
        }

        // 设置orgId（从当前登录用户获取，保证数据隔离）
        reqVo.setOrgId(authUser.getOrgId());

        // 获取授权范围内的用户ID集合
        Set<Long> authScopeUserIds = roleDataPermissionService.getCurrentUserAuthScopeUserIds(authUser);

        if (CollUtil.isEmpty(authScopeUserIds)) {
            return BaseResult.ofSuccess(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        }

        // 排除当前登录人（切换后的用户）、原始用户、系统制单
        Long originalUserId = authUser.getUserId();
        List<Long> filteredUserIds = authScopeUserIds.stream()
                .filter(id -> !Objects.equals(id, loginUserId))
                .filter(id -> !Objects.equals(id, originalUserId))
                .filter(id -> !Objects.equals(id, NumberConstants.LONG_ZERO))
                .filter(id -> !Objects.equals(id, com.huake.erp.model.base.constants.CommonConstants.SYSTEM_BY))
                .collect(Collectors.toList());

        if (CollUtil.isEmpty(filteredUserIds)) {
            return BaseResult.ofSuccess(new Page<>(reqVo.getPageNum(), reqVo.getPageSize()));
        }

        // MyBatis-Plus 分页查询
        Page<SwitchAccountUserVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        Page<SwitchAccountUserVo> resultPage = sysUserAppMapper.selectSwitchUserPage(page, reqVo, filteredUserIds);

        if (resultPage == null || CollUtil.isEmpty(resultPage.getRecords())) {
            return BaseResult.ofSuccess(resultPage);
        }

        // 填充头像URL（avatarPath存的是文件关联ID，需要转换为实际路径）
        fillAvatarPaths(resultPage.getRecords());

        return BaseResult.ofSuccess(resultPage);
    }

    /**
     * 批量填充头像实际路径
     * <p>
     * avatarPath字段存储的是文件关联ID（account_avatar_id），
     * 需要通过 IFileRelatedSearchService 转换为实际的文件访问路径
     * </p>
     *
     * @param switchUsers 用户列表
     */
    private void fillAvatarPaths(List<SwitchAccountUserVo> switchUsers) {
        // 收集所有需要转换的头像ID
        Set<Long> avatarRelatedIds = new HashSet<>();
        for (SwitchAccountUserVo account : switchUsers) {
            if (account.getAvatarPath() != null && !account.getAvatarPath().trim().isEmpty()) {
                try {
                    avatarRelatedIds.add(Long.valueOf(account.getAvatarPath()));
                } catch (NumberFormatException e) {
                    log.warn("无效的头像路径格式: userId={}, avatarPath={}", account.getUserId(), account.getAvatarPath());
                }
            }
        }

        if (CollUtil.isEmpty(avatarRelatedIds)) {
            // 没有头像需要转换，清空无效的avatarPath
            switchUsers.forEach(u -> {
                if (u.getAvatarPath() != null && u.getAvatarPath().trim().isEmpty()) {
                    u.setAvatarPath(null);
                }
            });
            return;
        }

        // 批量查询文件路径
        List<BizFileResp> fileRespList = fileRelatedSearchService.getFullFileByRelatedIds(avatarRelatedIds);
        Map<Long, BizFileResp> fileIdValuePathMap = fileRespList.stream()
                .collect(Collectors.toMap(BizFileResp::getRelatedId, Function.identity()));

        // 替换avatarPath为实际文件路径
        for (SwitchAccountUserVo account : switchUsers) {
            if (account.getAvatarPath() != null && !account.getAvatarPath().trim().isEmpty()) {
                try {
                    Long avatarId = Long.valueOf(account.getAvatarPath());
                    if (fileIdValuePathMap.containsKey(avatarId)) {
                        account.setAvatarPath(fileIdValuePathMap.get(avatarId).getFilePath());
                    } else {
                        account.setAvatarPath(null);
                    }
                } catch (NumberFormatException e) {
                    log.warn("无效的头像路径格式: userId={}, avatarPath={}", account.getUserId(), account.getAvatarPath());
                    account.setAvatarPath(null);
                }
            }
        }
    }
}
