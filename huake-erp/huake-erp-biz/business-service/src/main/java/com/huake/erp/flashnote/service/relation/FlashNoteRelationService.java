package com.huake.erp.flashnote.service.relation;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.flashnote.dao.FlashNoteRelationTargetMapper;
import com.huake.erp.flashnote.service.FlashNotePermissionService;
import com.huake.erp.flashnote.vo.resp.FlashNoteTargetResp;
import com.huake.erp.model.base.msg.FlashNoteErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.aspect.DataScopeAspect;
import com.huake.erp.user.entity.SysDept;
import com.huake.erp.user.service.SysDeptService;
import com.huake.erp.user.service.SysRoleDataPermissionService;
import com.huake.erp.user.service.SysUserDeptService;
import com.huake.erp.user.vo.resp.CurrUserMenuRespVo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.List;
import java.util.Set;
import javax.annotation.Resource;

/**
 * AI 云记的关联业务与关联对象：只给当前用户有菜单权限的业务，对象只查该菜单数据权限范围内的数据。
 *
 * @author kian
 * @since 2026-11-19
 */
@Service
public class FlashNoteRelationService {

    /**
     * 没输关键字时列最近几条；搜索时最多返回几条
     */
    private static final int RECENT_LIMIT = 10;
    private static final int SEARCH_LIMIT = 20;
    /**
     * 数据权限范围里的 0 表示该菜单下全部可见
     */
    private static final long SCOPE_ALL = 0L;

    @Resource
    private SysUserDeptService userDeptService;
    @Resource
    private SysDeptService deptService;
    @Resource
    private FlashNoteRelationTargetMapper targetMapper;
    @Resource
    private SysRoleDataPermissionService roleDataPermissionService;

    /**
     * 当前用户可选的关联业务。
     *
     * @return 业务
     */
    public List<FlashNoteRelationType> availableTypes() {
        SecurityUserInfo user = FlashNotePermissionService.requireOrgUser();
        return Arrays.stream(FlashNoteRelationType.values()).filter(t -> menuOf(user, t) != null).toList();
    }

    /**
     * 关联对象：没有关键字时返回最近 10 条，有关键字时搜索；只在用户对该业务菜单的数据权限范围内查。
     *
     * @param typeCode 业务编码
     * @param keyword  关键字（可空）
     * @return 对象
     */
    public List<FlashNoteTargetResp> targets(String typeCode, String keyword) {
        String kw = StrUtil.isBlank(keyword) ? null : keyword.trim();
        return query(typeCode, kw, kw == null ? RECENT_LIMIT : SEARCH_LIMIT, null, true);
    }

    /**
     * 关联前核对：对象必须在当前用户对该业务的数据权限范围内，名称以库里的为准（不信前端传的）。
     *
     * @param typeCode 业务编码
     * @param objectId 对象 id
     * @return 对象（含权威名称）
     * @throws ServiceException 没有该业务权限，或对象不在数据权限范围内
     */
    public FlashNoteTargetResp resolveForLink(String typeCode, Long objectId) {
        return resolve(typeCode, objectId, true);
    }

    /**
     * 鉴权业务详情入口，包括仍有权访问的回收站对象。
     *
     * @param typeCode 业务类型
     * @param objectId 对象 ID
     * @return 可见的业务对象
     */
    public FlashNoteTargetResp resolveVisible(String typeCode, Long objectId) {
        return resolve(typeCode, objectId, false);
    }

    /**
     * 按入口的状态要求鉴权指定对象。
     *
     * @param typeCode 业务类型
     * @param objectId 对象 ID
     * @param selectableOnly 是否限制为可新建关联的状态
     * @return 已鉴权对象
     */
    private FlashNoteTargetResp resolve(String typeCode, Long objectId, boolean selectableOnly) {
        if (objectId == null) {
            throw new ServiceException(FlashNoteErrorCode.RELATION_TARGET_REQUIRED);
        }
        List<FlashNoteTargetResp> found = query(typeCode, null, 1, Set.of(objectId), selectableOnly);
        if (found.isEmpty()) {
            throw new ServiceException(FlashNoteErrorCode.RELATION_TARGET_NOT_ACCESSIBLE);
        }
        return found.get(0);
    }

    /**
     * 按业务批量核对历史对象，缺少菜单、未知类型和失权对象均按不可见处理。
     *
     * @param idsByType 各业务待核对的对象 ID
     * @return 以输入业务编码为键的可见 ID 集合
     */
    public Map<String, Set<Long>> accessibleIds(Map<String, Collection<Long>> idsByType) {
        SecurityUserInfo user = FlashNotePermissionService.requireOrgUser();
        Map<String, Set<Long>> result = MapUtil.newHashMap(idsByType.size());
        idsByType.keySet().forEach(key -> result.put(key, Set.of()));
        for (FlashNoteRelationType type : FlashNoteRelationType.values()) {
            CurrUserMenuRespVo menu = menuOf(user, type);
            if (menu == null) {
                continue;
            }
            List<String> keys = idsByType.keySet().stream().filter(type.name()::equalsIgnoreCase).toList();
            Set<Long> ids = keys.stream().flatMap(key -> idsByType.get(key).stream())
                    .filter(Objects::nonNull).collect(Collectors.toSet());
            if (!ids.isEmpty()) {
                Set<Long> visible = query(user, type, menu, null, ids.size(), ids, false).stream()
                        .map(FlashNoteTargetResp::getObjectId).collect(Collectors.toSet());
                keys.forEach(key -> result.put(key, visible));
            }
        }
        return result;
    }

    /**
     * 校验业务菜单后查询对象。
     *
     * @param typeCode 业务类型
     * @param kw 搜索关键字
     * @param limit 返回上限
     * @param objectIds 指定对象，空引用表示不限定
     * @param selectableOnly 是否限制为可新建关联的状态
     * @return 有数据权限的对象
     */
    private List<FlashNoteTargetResp> query(String typeCode, String kw, int limit, Collection<Long> objectIds, boolean selectableOnly) {
        SecurityUserInfo user = FlashNotePermissionService.requireOrgUser();
        FlashNoteRelationType type = FlashNoteRelationType.of(typeCode)
                .orElseThrow(() -> new ServiceException(FlashNoteErrorCode.RELATION_TYPE_UNSUPPORTED));
        CurrUserMenuRespVo menu = menuOf(user, type);
        if (menu == null) {
            throw new ServiceException(FlashNoteErrorCode.NO_PERMISSION, type.getLabel());
        }
        return query(user, type, menu, kw, limit, objectIds, selectableOnly);
    }

    /**
     * 将当前账号的数据范围应用到对应业务的对象查询。
     *
     * @param user 当前身份
     * @param type 业务类型
     * @param menu 已授权菜单
     * @param kw 搜索关键字
     * @param limit 返回上限
     * @param objectIds 指定对象，空引用表示不限定
     * @param selectableOnly 是否限制为可新建关联的状态
     * @return 有数据权限的对象
     */
    private List<FlashNoteTargetResp> query(SecurityUserInfo user, FlashNoteRelationType type, CurrUserMenuRespVo menu,
                                            String kw, int limit, Collection<Long> objectIds, boolean selectableOnly) {
        Set<Long> scopeUsers = scopeUsers(user, menu);
        Long self = scopeUsers.contains(SCOPE_ALL) ? null : user.getUserId();
        Long orgId = user.getOrgId();
        Long tenantId = user.getTenantId();
        List<FlashNoteTargetResp> list = switch (type) {
            case CUSTOMER -> targetMapper.customers(kw, scopeSql(scopeUsers, "us", "user_id"), limit, objectIds, orgId, tenantId, selectableOnly);
            case SUPPLIER -> targetMapper.suppliers(kw, scopeSql(scopeUsers, "bcu", "user_id"), limit, objectIds, orgId, tenantId, selectableOnly);
            case CARRIER -> targetMapper.carriers(kw, scopeSql(scopeUsers, "bcu", "user_id"), limit, objectIds, orgId, tenantId, selectableOnly);
            case SERVICE_PROVIDER -> targetMapper.serviceProviders(kw, limit, objectIds, orgId, tenantId);
            case MEETING -> targetMapper.meetings(kw, self, meetingDepartments(self, orgId), limit, objectIds, orgId, tenantId);
            case TALK -> targetMapper.talks(kw, self, limit, objectIds, orgId, tenantId);
            case AFTER_SALE -> targetMapper.afterSales(kw, scopeSql(scopeUsers, "b", "create_by"), limit, objectIds, orgId, tenantId);
            case EXHIBITION_VISIT -> targetMapper.exhibitionVisits(kw, scopeSql(scopeUsers, "b", "create_by"), limit, objectIds, orgId, tenantId);
            case INTERVIEW -> targetMapper.interviews(kw, self, limit, objectIds, orgId, tenantId);
        };
        List<FlashNoteTargetResp> result = new ArrayList<>(list);
        result.forEach(item -> {
            item.setObjectType(type.name());
            item.setTypeName(type.getLabel());
        });
        return result;
    }

    /**
     * 查询当前业务账号直接所属部门及本组织上级部门。
     *
     * @param userId 当前用户 ID，全部可见时为空
     * @param orgId 当前组织 ID
     * @return 用于匹配会议部门邀请的部门 ID
     */
    private List<Long> meetingDepartments(Long userId, Long orgId) {
        if (userId == null) {
            return List.of();
        }
        List<Long> direct = userDeptService.getDeptByUserIds(Set.of(userId)).stream()
                .map(SysDept::getDeptId).toList();
        return direct.isEmpty() ? List.of() : deptService.getParentDepts(direct).stream()
                .filter(d -> orgId.equals(d.getOrgId())).map(SysDept::getDeptId).distinct().toList();
    }

    /** 组织总经理可见本组织全部业务数据，其他用户按角色权限查询。 */
    private Set<Long> scopeUsers(SecurityUserInfo user, CurrUserMenuRespVo menu) {
        if (user.isOrgGeneralManager()) {
            return Set.of(SCOPE_ALL);
        }
        Set<Long> users = roleDataPermissionService.getCurrentUserAuthScopeUser(user, String.valueOf(menu.getMenuId()));
        return CollUtil.isEmpty(users) ? Set.of() : users;
    }

    private static String scopeSql(Set<Long> scopeUsers, String alias, String column) {
        return DataScopeAspect.buildDataScopeSql(scopeUsers, alias, column);
    }

    /**
     * 用户拥有的该业务菜单；没有权限返回空。
     */
    private static CurrUserMenuRespVo menuOf(SecurityUserInfo user, FlashNoteRelationType type) {
        if (user == null) {
            return null;
        }
        return CollUtil.emptyIfNull(user.getMenuList()).stream()
                .filter(m -> type.getMenuPermission().equals(m.getPermission())).findFirst().orElse(null);
    }
}
