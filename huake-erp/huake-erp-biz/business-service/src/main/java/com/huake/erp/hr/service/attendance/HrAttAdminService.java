package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttAdminMapper;
import com.huake.erp.hr.entity.attendance.HrAttAdmin;
import com.huake.erp.hr.entity.attendance.HrAttOperationLog;
import com.huake.erp.hr.enums.attendance.HrAttAdminGrantSourceEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogActionEnum;
import com.huake.erp.hr.enums.attendance.HrAttLogModuleEnum;
import com.huake.erp.hr.vo.req.attendance.HrAttAdminSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttAdminRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.entity.SysUserMenu;
import com.huake.erp.user.enums.RoleTypeEnum;
import com.huake.erp.user.service.SysUserMenuService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 行政考勤管理员服务（名单式维护：每次提交最新一批，整体替换；与快捷授权联动同一事务）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Slf4j
@Service
public class HrAttAdminService extends ServiceImpl<HrAttAdminMapper, HrAttAdmin> {

    /**
     * 快捷授权固定直授的菜单：考勤记录、考勤统计、考勤设置三个功能菜单（PRD 3.1.4.1，不含考勤管理目录）
     */
    private static final List<Long> QUICK_AUTH_MENU_IDS = List.of(
            2097941915315585024L, 2118154393383165952L, 2118154563743211520L, 2118154777631744000L,
            2118155091134996480L, 2097942028855394304L, 2118155303232561152L, 2097942491831058432L,
            2118158983927259136L, 2118159107336265728L, 2118159338484359168L, 2118159518617133056L,
            2118159646065254400L, 2118159798352044032L, 2118159951335088128L, 2118160241115357184L,
            2097935296187973632L, 2092794962201399296L);

    @Resource
    private HrAttOperationLogService hrAttOperationLogService;
    @Resource
    private SysUserMenuService sysUserMenuService;

    /**
     * 使用当前登录组织和用户实时判断考勤管理员身份，不缓存以保证撤权及时生效。
     *
     * @return 当前用户是否为当前组织的考勤管理员
     */
    public boolean isCurrentUserAdmin() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return baseMapper.existsAdmin(simpleUser.getOrgId(), simpleUser.getUserId());
    }

    /**
     * 查询组织内考勤管理员列表。
     *
     * @return 管理员列表
     */
    public BaseResult<List<HrAttAdminRespVo>> listAdmins() {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<HrAttAdminRespVo> list = baseMapper.selectAdminList(user.getOrgId());
        for (HrAttAdminRespVo record : list) {
            record.setGrantSourceName(HrAttAdminGrantSourceEnum.getNameByCode(record.getGrantSource()));
        }
        return BaseResult.ofSuccess(list);
    }

    /**
     * 整体保存考勤管理员名单（校验非空/未禁用 → 差集授权撤权 → 删旧插新；与直授权限同一事务回滚）。
     *
     * @param reqVo 保存请求
     * @return 操作结果
     */
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(cacheNames = {"menu", "user"}, allEntries = true)
    public BaseResult<Void> save(HrAttAdminSaveReqVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Long orgId = user.getOrgId();
        List<Long> userIds = reqVo.getUserIds();

        // 1. 空名单阻断（PRD 3.1.4：至少保留一名有效考勤管理员）
        if (CollUtil.isEmpty(userIds)) {
            throw new ServiceException(HrErrorCode.HR_ATT_ADMIN_IDS_EMPTY);
        }

        // 2. 禁用用户阻断，按 PRD 提示姓名
        List<HrAttAdminRespVo> users = baseMapper.selectUserStatus(orgId, userIds);
        for (HrAttAdminRespVo item : users) {
            if (NumberConstants.INTEGER_ONE.equals(item.getUserStatus())) {
                throw new ServiceException(HrErrorCode.HR_ATT_ADMIN_USER_DISABLED, item.getUserName());
            }
        }

        // 2.5 保存前取原名单（供操作日志做前后对比）
        List<HrAttAdminRespVo> oldList = baseMapper.selectAdminList(orgId);

        // 3. 名单差集驱动快捷授权/撤权：总经理跳过授权与撤权动作（PRD 3.1.4.1）
        List<Long> oldUserIds = oldList.stream().map(HrAttAdminRespVo::getUserId).toList();
        Set<Long> gmUserIds = new HashSet<>(baseMapper.selectGeneralManagerUserIds(orgId, RoleTypeEnum.GENERAL_MANAGER.getRoleType(),
                new ArrayList<>(CollUtil.unionDistinct(oldUserIds, userIds))));
        List<Long> addedUserIds = CollUtil.subtract(userIds, new HashSet<>(oldUserIds))
                .stream().filter(id -> !gmUserIds.contains(id)).toList();
        List<Long> removedUserIds = CollUtil.subtract(oldUserIds, new HashSet<>(userIds))
                .stream().filter(id -> !gmUserIds.contains(id)).toList();
        revokeQuickAuthMenus(removedUserIds);
        grantQuickAuthMenus(addedUserIds);

        // 4. 整体替换名单，授权来源按是否总经理落标记
        baseMapper.deleteByOrgId(orgId);
        Date now = new Date();
        List<HrAttAdmin> admins = new ArrayList<>(userIds.size());
        for (HrAttAdminRespVo item : users) {
            HrAttAdmin admin = new HrAttAdmin();
            admin.setUserId(item.getUserId());
            admin.setGrantSource(gmUserIds.contains(item.getUserId())
                    ? HrAttAdminGrantSourceEnum.GM_INHERENT.getCode()
                    : HrAttAdminGrantSourceEnum.QUICK_GRANT.getCode());
            admin.setCreateBy(user.getUserId());
            admin.setCreateTime(now);
            admin.setUpdateBy(user.getUserId());
            admin.setUpdateTime(now);
            admin.setOrgId(orgId);
            admin.setTenantId(user.getTenantId());
            admins.add(admin);
        }
        // 查不到的用户（已删除）不落库，但至少保证名单非空
        if (CollUtil.isNotEmpty(admins)) {
            saveBatch(admins);
        }

        // 5. 手动写操作日志：原名单 → 新名单（姓名实时取 sys_user，管理员为名单整体替换，无实体注解切面可复用）
        if (!oldList.stream().map(HrAttAdminRespVo::getUserId).sorted().toList()
                .equals(users.stream().map(HrAttAdminRespVo::getUserId).sorted().toList())) {
            saveAdminOperationLog(user, orgId, oldList, users, now);
        }
        log.info("考勤管理员名单保存完成，count={}，added={}，removed={}",
                admins.size(), addedUserIds, removedUserIds);
        return BaseResult.ofSuccess();
    }

    /**
     * 考勤管理员快捷授权：直授考勤管理菜单，仅增量插入（已有菜单行跳过，避免唯一键冲突）。
     *
     * @param userIds 新增的普通管理员用户ID列表
     */
    public void grantQuickAuthMenus(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 1. 查询已存在的快捷授权菜单行，已拥有（任意来源写入的用户直授）不再重复插入
        List<SysUserMenu> existingMenus = sysUserMenuService.list(new LambdaQueryWrapper<SysUserMenu>()
                .in(SysUserMenu::getUserId, userIds)
                .in(SysUserMenu::getMenuId, QUICK_AUTH_MENU_IDS)
                .eq(SysUserMenu::getOrgId, user.getOrgId()));
        Set<String> existingKeys = new HashSet<>();
        for (SysUserMenu item : existingMenus) {
            existingKeys.add(item.getUserId() + ":" + item.getMenuId());
        }
        // 2. 只插入缺失的"用户-菜单"组合
        List<SysUserMenu> userMenus = new ArrayList<>();
        for (Long userId : userIds) {
            for (Long menuId : QUICK_AUTH_MENU_IDS) {
                if (existingKeys.contains(userId + ":" + menuId)) {
                    continue;
                }
                SysUserMenu userMenu = new SysUserMenu();
                userMenu.setUserId(userId);
                userMenu.setMenuId(menuId);
                userMenu.setOrgId(user.getOrgId());
                userMenu.setTenantId(user.getTenantId());
                userMenus.add(userMenu);
            }
        }
        if (CollUtil.isEmpty(userMenus)) {
            log.info("考勤管理员快捷授权跳过，用户均已拥有考勤菜单，userIds={}", userIds);
            return;
        }
        sysUserMenuService.getBaseMapper().batchInsert(userMenus);
        log.info("考勤管理员快捷授权完成，userIds={}，menuIds={}", userIds, QUICK_AUTH_MENU_IDS);
    }

    /**
     * 考勤管理员快捷撤权：仅移除快捷授权写入的考勤管理菜单行，
     * 不影响角色权限及通过其他功能形成的用户直授权限（PRD 3.1.4.1）。
     *
     * @param userIds 移除的普通管理员用户ID列表
     */
    public void revokeQuickAuthMenus(List<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        sysUserMenuService.remove(new LambdaQueryWrapper<SysUserMenu>()
                .in(SysUserMenu::getUserId, userIds)
                .in(SysUserMenu::getMenuId, QUICK_AUTH_MENU_IDS)
                .eq(SysUserMenu::getOrgId, user.getOrgId()));
        log.info("考勤管理员快捷撤权完成，userIds={}，menuIds={}", userIds, QUICK_AUTH_MENU_IDS);
    }

    /**
     * 写入考勤管理员名单维护操作日志（手工组装，保存失败则回滚业务，确保审计完整）。
     *
     * @param user    当前用户
     * @param orgId   组织ID
     * @param oldList 原管理员名单
     * @param newList 新管理员名单（实时姓名）
     * @param now     操作时间
     */
    private void saveAdminOperationLog(SimpleUserInfo user, Long orgId, List<HrAttAdminRespVo> oldList,
                                       List<HrAttAdminRespVo> newList, Date now) {
        String beforeNames = summarizeNames(oldList.stream().map(HrAttAdminRespVo::getUserName).toList());
        String afterNames = summarizeNames(newList.stream().map(HrAttAdminRespVo::getUserName).toList());
        Map<String, Object> item = new HashMap<>(4);
        item.put("item", "管理员名单");
        item.put("before", beforeNames);
        item.put("after", afterNames);

        HrAttOperationLog record = new HrAttOperationLog();
        record.setId(IdWorker.getId());
        record.setModule(HrAttLogModuleEnum.BASIC_SETTING.getCode());
        record.setAction(HrAttLogActionEnum.UPDATE.getCode());
        record.setTargetType(HrAttLogModuleEnum.BASIC_SETTING.getCode());
        record.setTargetId(orgId);
        record.setOperationKey(hrAttOperationLogService.operationKey(orgId));
        record.setTargetName("考勤管理员名单");
        record.setSummary("维护考勤管理员名单");
        record.setChangeJson(JSONUtil.toJsonStr(Collections.singletonList(item)));
        record.setEffectiveMode(NumberConstants.INTEGER_ONE);
        record.setOperatorId(user.getUserId());
        record.setOperatorName(user.getRealName());
        record.setCreateTime(now);
        record.setOrgId(orgId);
        record.setTenantId(user.getTenantId());
        hrAttOperationLogService.enqueue(record, user);
    }

    /**
     * 管理员名单明细最多固化20个姓名，避免变更JSON无限增长。
     */
    private String summarizeNames(List<String> names) {
        return names.size() <= 20 ? String.join("、", names)
                : String.join("、", names.subList(0, 20)) + " 等 " + names.size() + " 人";
    }
}
