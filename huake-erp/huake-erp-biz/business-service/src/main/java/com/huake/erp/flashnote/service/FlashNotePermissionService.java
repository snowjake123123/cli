package com.huake.erp.flashnote.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.dao.FlashNoteMapper;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * AI 云记的权限：按钮权限 + 谁能看、谁能改哪些云记。
 *
 * <p>可见 = 同组织下创建人在我的数据权限范围内（「AI 云记」菜单的角色数据权限，始终含自己）或我是参与者；
 * 可改 = 同组织下创建人在我的数据权限范围内（参与者只能看）。租户管理员不能使用云记。
 * 改标题、删除只认记录人本人（{@link #loadOwned}），上级和管理员也不行。
 * 两条规则都只写成一个查询条件（{@link #applyVisible} / {@link #applyEditable}），列表和按 ID 读取共用，
 * 业务代码一律通过 {@link #loadViewable} / {@link #loadEditable} 取云记，不直接按 ID 查。</p>
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Service
public class FlashNotePermissionService {
    /**
     * AI 云记权限码（菜单「AI › AI 云记」及其按钮；见 flyway 仓库 V6.2.1.1120.1004__ai_module_menu_dml.sql）
     */
    public static final String PERM_VIEW = "ai:note:list";
    public static final String PERM_RECORD = "ai:note:record";
    public static final String PERM_IMPORT = "ai:note:import";
    public static final String PERM_DELETE = "ai:note:delete";
    public static final String PERM_VOICEPRINT = "ai:note:voiceprint";
    public static final String PERM_CONFIG = "ai:note:config";

    /**
     * 数据权限范围里的 0 表示本组织全部可见
     */
    private static final long SCOPE_ALL = 0L;
    private static final String PARTICIPANT_EXISTS = "EXISTS (SELECT 1 FROM fn_note_participant p "
            + "WHERE p.note_id = fn_note.note_id AND p.tenant_id = fn_note.tenant_id AND p.user_id = {0} AND p.delete_flag = 0)";

    @Resource
    private FlashNoteMapper flashNoteMapper;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    /**
     * 当前用户的数据范围。一次请求里算一次，传给后面的查询复用。
     *
     * @param tenantId    当前租户
     * @param me          当前用户
     * @param orgId       当前组织
     * @param all         本组织内是否全部可见
     * @param creators    可见哪些人创建的云记（含自己；all 为 true 时不用）
     * @param switched    当前是否切换了账号
     */
    @SuppressWarnings("PMD.LowerCamelCaseVariableNamingRule")
    public record Scope(Long tenantId, Long me, Long orgId, boolean all, Set<Long> creators, boolean switched) {
    }

    /**
     * 当前用户 id
     *
     * @return 用户 id
     */
    public Long currentUserId() {
        return requireOrgUser().getUserId();
    }

    /**
     * 与平台切换账号判定保持一致，只有缺失账号信息时才比较用户 ID。
     *
     * @param user 当前身份
     * @return 当前身份是否代理了另一个账号
     */
    public static boolean isSwitchedAccount(SecurityUserInfo user) {
        if (user == null || user.getOriginalUser() == null) {
            return false;
        }
        var original = user.getOriginalUser();
        if (original.getAccountId() != null && user.getAccountId() != null) {
            return !Objects.equals(original.getAccountId(), user.getAccountId());
        }
        return original.getUserId() != null && !Objects.equals(original.getUserId(), user.getUserId());
    }

    /** 写入或申请写入凭证前校验账号。 */
    public void requireWritable() {
        if (isSwitchedAccount(requireOrgUser())) {
            throw new ServiceException(FlashNoteErrorCode.SWITCHED_ACCOUNT_READONLY);
        }
    }

    /**
     * 取得审计记录的实际操作人。
     *
     * @param user 当前身份
     * @return 原操作人 ID
     */
    public static Long operatorId(SecurityUserInfo user) {
        return user.getOriginalUser() == null || user.getOriginalUser().getUserId() == null ? user.getUserId() : user.getOriginalUser().getUserId();
    }

    /**
     * 是否有某项 AI 云记操作权限（组织总经理拥有本组织权限）。
     *
     * @param permission 权限码
     * @return 是否
     */
    public boolean has(String permission) {
        SecurityUserInfo user = currentUser();
        if (user == null) {
            return false;
        }
        return user.isOrgGeneralManager() || CollUtil.emptyIfNull(user.getMenuList()).stream().anyMatch(m -> permission.equals(m.getPermission()));
    }

    /**
     * 要求有某项操作权限。
     *
     * @param permission 权限码
     * @param action     操作名称（提示用）
     */
    public void require(String permission, String action) {
        if (!has(permission)) {
            throw new ServiceException(FlashNoteErrorCode.NO_PERMISSION, action);
        }
    }

    /**
     * 当前用户的数据范围。
     *
     * @return 范围
     */
    public Scope scope() {
        SecurityUserInfo user = requireOrgUser();
        Long me = user.getUserId();
        Set<Long> creators = new HashSet<>(Set.of(me));
        Long orgId = user.getOrgId();
        if (user.isOrgGeneralManager()) {
            return new Scope(user.getTenantId(), me, orgId, true, creators, isSwitchedAccount(user));
        }
        CollUtil.emptyIfNull(user.getMenuList()).stream().filter(m -> PERM_VIEW.equals(m.getPermission())).findFirst()
                .ifPresent(menu -> creators.addAll(
                        roleDataPermissionService.getCurrentUserAuthScopeUser(user, String.valueOf(menu.getMenuId()))));
        return new Scope(user.getTenantId(), me, orgId, creators.remove(SCOPE_ALL), creators, isSwitchedAccount(user));
    }

    /**
     * 判断当前用户是否可修改指定云记（与 {@link #applyEditable} 规则一致）。
     *
     * @param note  云记
     * @param scope 数据范围
     * @return 是否可改
     */
    public boolean canEdit(FlashNote note, Scope scope) {
        if (scope.switched() || !Objects.equals(note.getTenantId(), scope.tenantId()) || !Objects.equals(note.getOrgId(), scope.orgId())) {
            return false;
        }
        return scope.all() || scope.creators().contains(note.getCreateBy());
    }

    /**
     * 给查询加上「我能看的云记」条件。
     *
     * @param wrapper 查询
     * @param scope   数据范围
     */
    public void applyVisible(LambdaQueryWrapper<FlashNote> wrapper, Scope scope) {
        wrapper.eq(FlashNote::getTenantId, scope.tenantId()).eq(FlashNote::getOrgId, scope.orgId());
        if (!scope.all()) {
            wrapper.and(w -> w.in(FlashNote::getCreateBy, scope.creators()).or()
                    .apply(PARTICIPANT_EXISTS, scope.me()));
        }
    }

    /**
     * 给查询加上「我能改的云记」条件。
     *
     * @param wrapper 查询
     * @param scope   数据范围
     */
    public void applyEditable(LambdaQueryWrapper<FlashNote> wrapper, Scope scope) {
        if (scope.switched()) {
            wrapper.apply("1 = 0");
            return;
        }
        wrapper.eq(FlashNote::getTenantId, scope.tenantId()).eq(FlashNote::getOrgId, scope.orgId());
        if (!scope.all()) {
            wrapper.in(FlashNote::getCreateBy, scope.creators());
        }
    }

    /** 检查服务间传递的云记与当前组织身份一致。 */
    public static void requireNoteOrg(FlashNote note) {
        SecurityUserInfo user = requireOrgUser();
        if (note == null || !user.getOrgId().equals(note.getOrgId()) || !user.getTenantId().equals(note.getTenantId())) {
            throw new ServiceException(FlashNoteErrorCode.NOTE_NOT_VIEWABLE);
        }
    }

    /** 子表没有 org_id，读子表时通过所属云记同时限定租户和组织。 */
    public static <T> LambdaQueryWrapper<T> scopedChildren() {
        SecurityUserInfo user = requireOrgUser();
        return new LambdaQueryWrapper<T>().apply("note_id IN (SELECT n.note_id FROM fn_note n "
                + "WHERE n.tenant_id = {0} AND n.org_id = {1} AND n.delete_flag = 0)", user.getTenantId(), user.getOrgId());
    }

    /**
     * 取一条我能看的云记。
     *
     * @param noteId 云记 id
     * @return 云记
     * @throws ServiceException 不存在或无权查看
     */
    public FlashNote loadViewable(Long noteId) {
        return loadViewable(noteId, scope());
    }

    /** 复用当前请求已计算的数据范围。 */
    FlashNote loadViewable(Long noteId, Scope scope) {
        LambdaQueryWrapper<FlashNote> wrapper = byId(noteId);
        applyVisible(wrapper, scope);
        return orThrow(flashNoteMapper.selectOne(wrapper), FlashNoteErrorCode.NOTE_NOT_VIEWABLE);
    }

    /**
     * 取一条我能改的云记（关联、改说话人、重新生成）。
     *
     * @param noteId 云记 id
     * @return 云记
     * @throws ServiceException 不存在或无权修改
     */
    public FlashNote loadEditable(Long noteId) {
        requireWritable();
        LambdaQueryWrapper<FlashNote> wrapper = byId(noteId);
        applyEditable(wrapper, scope());
        return orThrow(flashNoteMapper.selectOne(wrapper), FlashNoteErrorCode.NOTE_NOT_EDITABLE);
    }

    /**
     * 校验写权限并锁定当前云记，串行化关联变更。
     *
     * @param noteId 云记 ID
     * @return 锁定的云记
     */
    FlashNote lockEditable(Long noteId) {
        requireWritable();
        LambdaQueryWrapper<FlashNote> wrapper = byId(noteId);
        applyEditable(wrapper, scope());
        return orThrow(flashNoteMapper.selectOne(wrapper.last("FOR UPDATE")), FlashNoteErrorCode.NOTE_NOT_EDITABLE);
    }

    /**
     * 取一条我自己记录的云记（改标题、删除）。
     *
     * @param noteId 云记 id
     * @return 云记
     * @throws ServiceException 不存在或不是本人记录的
     */
    public FlashNote loadOwned(Long noteId) {
        requireWritable();
        SecurityUserInfo user = requireOrgUser();
        Long me = user.getUserId();
        LambdaQueryWrapper<FlashNote> wrapper = byId(noteId).eq(FlashNote::getCreateBy, me)
                .eq(FlashNote::getTenantId, user.getTenantId()).eq(FlashNote::getOrgId, user.getOrgId());
        return orThrow(flashNoteMapper.selectOne(wrapper), FlashNoteErrorCode.NOTE_NOT_OWNED);
    }

    private static LambdaQueryWrapper<FlashNote> byId(Long noteId) {
        if (noteId == null) {
            throw new ServiceException(FlashNoteErrorCode.NOTE_ID_REQUIRED);
        }
        return new LambdaQueryWrapper<FlashNote>().eq(FlashNote::getNoteId, noteId);
    }

    private static FlashNote orThrow(FlashNote note, ErrorCodeModel error) {
        if (note == null) {
            throw new ServiceException(error);
        }
        return note;
    }

    /** 要求有效的租户、组织和用户身份。 */
    public static SecurityUserInfo requireOrgUser() {
        SecurityUserInfo user = currentUser();
        if (user == null) {
            throw new ServiceException(FlashNoteErrorCode.NO_PERMISSION, "AI 云记");
        }
        return user;
    }

    /** 获取组织业务登录态，凭证缺失时返回空。 */
    public static SecurityUserInfo currentUser() {
        return SecurityUtil.authenticatedOrgUser();
    }
}
