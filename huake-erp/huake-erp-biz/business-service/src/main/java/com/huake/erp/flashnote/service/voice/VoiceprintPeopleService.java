package com.huake.erp.flashnote.service.voice;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.flashnote.service.FlashNotePermissionService;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysUserDeptService;
import com.huake.erp.user.service.SysUserService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * 在声纹库里替谁登记声纹：本企业在用的账号里、「AI 云记」数据权限范围内的人（和云记列表能看谁同一范围），
 * 默认当前用户；部门取这个人所属的部门，一个部门时固定，多个部门时由登记人选。
 * 人员和部门的名称、层级由前端用系统的组织数据（选人组件）展示，这里只给范围和做校验。
 *
 * @author kian
 * @since 2026-11-20
 */
@Service
public class VoiceprintPeopleService {

    private static final int USER_ENABLED = 0;

    @Resource
    private FlashNotePermissionService permissionService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysUserDeptService userDeptService;
    @Resource
    private SysDeptService deptService;

    /**
     * 登记的人和部门。
     *
     * @param userId   用户 id
     * @param realName 姓名
     * @param deptName 部门名称（没有部门，或有多个部门没选时为空）
     */
    @SuppressWarnings("PMD.LowerCamelCaseVariableNamingRule")
    public record Chosen(Long userId, String realName, String deptName) {
    }

    /**
     * 可以替哪些人登记，当前用户排第一。
     *
     * @return 用户 id
     */
    public List<Long> candidateIds() {
        Long me = permissionService.currentUserId();
        return users(null).stream().map(SysUser::getUserId)
                .sorted(Comparator.comparing((Long id) -> !Objects.equals(id, me))).toList();
    }

    /**
     * 校验所选的人和部门。
     *
     * @param userId 用户（空为当前用户）
     * @param deptId 部门（这个人只有一个部门时可空）
     * @return 登记的人和部门
     */
    public Chosen choose(Long userId, Long deptId) {
        Long target = userId == null ? permissionService.currentUserId() : userId;
        SysUser user = users(target).stream().findFirst()
                .orElseThrow(() -> new ServiceException(FlashNoteErrorCode.VOICEPRINT_PERSON_OUT_OF_SCOPE));
        List<SysDept> depts = deptsOf(target);
        String deptName = null;
        if (deptId != null) {
            deptName = depts.stream().filter(d -> deptId.equals(d.getDeptId())).findFirst()
                    .orElseThrow(() -> new ServiceException(FlashNoteErrorCode.VOICEPRINT_DEPT_INVALID)).getDeptName();
        } else if (depts.size() == 1) {
            deptName = depts.get(0).getDeptName();
        }
        return new Chosen(user.getUserId(), user.getRealName(), deptName);
    }

    /**
     * 本企业在用、且在数据权限范围内的账号；only 不为空时只取这一个人。
     */
    private List<SysUser> users(Long only) {
        FlashNotePermissionService.Scope scope = permissionService.scope();
        // 给自己登记不受数据权限限制
        boolean self = only != null && only.equals(scope.me());
        return sysUserService.list(new LambdaQueryWrapper<SysUser>()
                .select(SysUser::getUserId, SysUser::getRealName)
                .eq(SysUser::getOrgId, scope.orgId())
                .eq(SysUser::getUserStatus, USER_ENABLED)
                .eq(only != null, SysUser::getUserId, only)
                .in(!scope.all() && !self, SysUser::getUserId, scope.creators()));
    }

    private List<SysDept> deptsOf(Long userId) {
        List<Long> deptIds = userDeptService.list(new LambdaQueryWrapper<SysUserDept>().eq(SysUserDept::getUserId, userId))
                .stream().map(SysUserDept::getDeptId).toList();
        return deptIds.isEmpty() ? List.of() : deptService.list(new LambdaQueryWrapper<SysDept>().in(SysDept::getDeptId, deptIds)
                .eq(SysDept::getOrgId, FlashNotePermissionService.requireOrgUser().getOrgId()));
    }
}
