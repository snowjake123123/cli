package com.huake.erp.hr.service;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.hr.vo.req.HrTalkFunnelReqVo;
import com.huake.erp.hr.vo.req.HrTalkOperateRecordPageReqVo;
import com.huake.erp.hr.vo.req.HrTalkTaskPageReqVo;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.vo.PermissionParamVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.dao.SysUserMapper;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 面谈任务权限查询 服务实现类（可见性集合组装 + 操作权限校验 + 全量数据例外识别）
 *
 * <p>全量数据例外走系统标准数据权限机制：数据权限范围集合含最大权限标识 0
 * （组织总经理，或角色/菜单数据范围配置为"全部"）即例外，不再依赖独立按钮权限。
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Slf4j
@Service
public class HrTalkTaskPermissionQueryService {

    /**
     * 数据权限最大权限哨兵值（集合含 0 表示不过滤，与 DataScopeAspect 口径一致）
     */
    private static final Long DATA_SCOPE_ALL = 0L;

    @Resource
    private SysUserQueryService userQueryService;

    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    @Resource
    private SysUserMapper sysUserMapper;

    @Resource
    private HttpServletRequest servletRequest;

    /**
     * 组装面谈任务列表/漏斗查询的可见性条件（当前用户身份 + 数据权限集合 + 全量例外标志）
     *
     * <p>不走 @DataScope 注解：切面注入串固定 AND 前缀，无法表达"静态可见条件 OR 数据权限"语义，
     * 故 Service 预查集合放入 ReqVo 透传。数据权限范围含 0（总经理/全部）时不组装集合，
     * 置 allDataPermission=true，SQL 跳过可见性片段（仅扩查看范围）。
     *
     * @param reqVo 查询条件（原地写入 userId/userIdsPermission/allDataPermission）
     * @param user  当前用户
     */
    public void fillVisibleCondition(HrTalkTaskPageReqVo reqVo, SecurityUserInfo user) {
        reqVo.setAllDataPermission(fillBaseVisibleCondition(reqVo, user));
    }

    /**
     * 组装漏斗查询可见性条件（漏斗 ReqVo 版）
     *
     * @param reqVo 漏斗查询条件
     * @param user  当前用户
     */
    public void fillVisibleCondition(HrTalkFunnelReqVo reqVo, SecurityUserInfo user) {
        reqVo.setAllDataPermission(fillBaseVisibleCondition(reqVo, user));
    }

    /**
     * 组装操作记录查询可见性条件（操作记录 ReqVo 版）
     *
     * @param reqVo 操作记录查询条件
     * @param user  当前用户
     */
    public void fillVisibleCondition(HrTalkOperateRecordPageReqVo reqVo, SecurityUserInfo user) {
        reqVo.setAllDataPermission(fillBaseVisibleCondition(reqVo, user));
    }

    /**
     * 基础可见性集合组装，创建人及主谈人范围严格使用系统数据权限，不额外叠加下属关系。
     *
     * @return true 表示数据权限范围含最大权限标识 0（全量数据例外），调用方据此跳过 SQL 可见性片段
     */
    private boolean fillBaseVisibleCondition(PermissionParamVo reqVo, SecurityUserInfo user) {
        reqVo.setUserId(user.getUserId());
        Set<Long> permissionUserIds = roleDataPermissionService.getCurrentUserAuthScopeUser(user,
                servletRequest.getHeader(CommonConstants.MENU_KEY));
        // 数据权限范围含 0（组织总经理，或角色/菜单数据范围配置为"全部"）即全量数据例外，无需组装集合
        if (CollUtil.isNotEmpty(permissionUserIds) && permissionUserIds.contains(DATA_SCOPE_ALL)) {
            return true;
        }
        List<Long> scopedUserIds = new ArrayList<>();
        if (CollUtil.isNotEmpty(permissionUserIds)) {
            // 系统制单标识(-1)不作为面谈任务可见依据：系统自动生成任务只按身份条件（主谈人/被面谈人/旁听人）判断
            scopedUserIds.addAll(permissionUserIds);
            scopedUserIds.remove(CommonConstants.SYSTEM_BY);
        }
        // 空范围也覆盖请求值，避免客户端传入的权限集合成为查询依据。
        reqVo.setUserIdsPermission(scopedUserIds);
        return false;
    }

    /**
     * 校验当前用户对指定任务的操作权限（主谈人及其直属/分属上级链 ∪ 创建人本人 ∪ 组织总经理）
     *
     * <p>2026-10-22 起修改/删除/取消统一口径：创建人可删除待面谈/已取消任务、可取消待面谈/进行中/待确认任务，
     * 全部调用方均传任务 createBy 纳入创建人（原"删除/取消不向创建人开放（草稿 L365/L367）"口径作废）。
     * 创建人上级的额外编辑、状态切换、取消及删除资格另由 hasCreatorSuperiorEditPermission 判定。
     *
     * @param interviewerId 任务主谈人账号id
     * @param createBy      任务创建人账号id，不授予创建人操作权限时传 null
     * @param orgId         当前组织id
     * @param userId        当前用户账号id
     * @return 有操作权限返回 true
     */
    public boolean hasOperatePermission(Long interviewerId, Long createBy, Long orgId, Long userId) {
        // 1. 主谈人本人及其直属/分属上级链（逐级向上穿透）
        Set<Long> operatorIds = userQueryService.selectUsersAllLeadersManager(List.of(interviewerId), orgId);
        // 2. 创建人本人（修改/删除/取消均授予；系统自动生成任务 createBy=-1，不构成任何人的身份）
        if (JHLongUtil.isNotNullOrZero(createBy)) {
            operatorIds.add(createBy);
        }
        return CollUtil.isNotEmpty(operatorIds) && operatorIds.contains(userId);
    }

    /**
     * 查询当前用户可按上级身份编辑的下属账号，直属与分属下级均逐级穿透。
     *
     * @param orgId 当前组织 ID
     * @param userId 当前用户账号 ID
     * @return 不含当前用户本人的下属账号集合，供列表在循环外一次装载
     */
    public Set<Long> listEditSubordinateUserIds(Long orgId, Long userId) {
        Set<Long> subordinateUserIds = sysUserMapper.selectUsersSubordinate(List.of(userId), orgId);
        if (CollUtil.isNotEmpty(subordinateUserIds)) {
            // 本人资格沿用原操作权限，不通过上级身份重复授予。
            subordinateUserIds.remove(userId);
        }
        return subordinateUserIds;
    }

    /**
     * 判断当前用户是否为创建人的上级，补充编辑、状态切换、取消及删除资格。
     *
     * @param createBy 任务创建人账号 ID
     * @param subordinateUserIds 当前用户的下属账号集合
     * @return 创建人属于当前用户下属时返回 true
     */
    public boolean hasCreatorSuperiorEditPermission(Long createBy, Set<Long> subordinateUserIds) {
        return CollUtil.isNotEmpty(subordinateUserIds) && subordinateUserIds.contains(createBy);
    }
}
