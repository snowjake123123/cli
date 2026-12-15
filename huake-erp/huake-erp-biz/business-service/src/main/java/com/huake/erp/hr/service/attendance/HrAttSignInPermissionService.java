package com.huake.erp.hr.service.attendance;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttSignInMapper;
import com.huake.erp.hr.vo.req.attendance.HrAttSignInScopeReqVo;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.aspect.DataScopeAspect;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Set;

/**
 * 签到记录、详情和统计共用的用户权限入口，在查询前统一准备DataScope授权范围。
 *
 * @author sunxk
 * @since 2026-10-15
 */
@Service
public class HrAttSignInPermissionService {
    private static final String STAT_PERMISSION = "hr:att:sign:in:stat";
    private static final String RECORD_PERMISSION = "hr:sign:In:recode:page";
    private static final String SETTING_PERMISSION = "hr:sign:In:recode:setting";

    @Resource
    private HrAttSignInMapper signInMapper;

    /**
     * 校验统计菜单授权；统计权限不代替对象档案权限。
     */
    public void checkStatMenu() {
        checkMenu(STAT_PERMISSION);
    }

    /**
     * PC记录列表及漏斗须有记录菜单，用户数据权限不能代替功能授权。
     */
    public void checkRecordMenu() {
        checkMenu(RECORD_PERMISSION);
    }

    /**
     * 保存组织签到设置须有维护权限，切换账号时只允许查看。
     */
    public void checkSettingMaintain() {
        if (SecurityUtil.isCheckLoginUser()) {
            throw new ServiceException(CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        }
        checkMenu(SETTING_PERMISSION);
    }

    /**
     * 统计可跳签到详情，但仍须在详情中重新校验人员数据范围。
     */
    public void checkDetailMenu() {
        checkMenu(RECORD_PERMISSION, STAT_PERMISSION);
    }

    /**
     * 多个业务入口共享详情时，具备其中任一菜单即可进入后续数据鉴权。
     */
    private void checkMenu(String... permissions) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user == null || CollUtil.isEmpty(user.getMenuList())
                || user.getMenuList().stream().noneMatch(menu -> menu != null
                && Arrays.asList(permissions).contains(menu.getPermission()))) {
            throw new ServiceException(CommonErrorCode.USER_NO_ROLE_PERMISSIONS);
        }
    }

    /**
     * 重置全部服务端上下文，切换账号强制本人；团队资格不依赖是否已有他人签到。
     */
    public void apply(HrAttSignInScopeReqVo reqVo, boolean forceSelf) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        reqVo.setOrgId(simpleUser.getOrgId());
        reqVo.setUserId(simpleUser.getUserId());
        // 不采信客户端继承字段中的权限SQL和授权ID；非本人查询由DataScope重新生成。
        reqVo.setParams(new HashMap<>());
        // 本人入口由SQL固定user_id，无需角色范围；团队入口由DataScope覆盖此空串。
        reqVo.getParams().put("dataScope", "");
        reqVo.setUserIdsPermission(null);
        reqVo.setDeptIdsPermission(null);
        reqVo.setPostIdsPermission(null);
        reqVo.setOnlySelf(true);
        if (forceSelf || SecurityUtil.isCheckLoginUser()) {
            return;
        }
        SecurityUserInfo user = SecurityUtil.getUser();
        if (user == null || (!Boolean.TRUE.equals(user.getIsTenantAdmin())
                && !user.isOrgGeneralManager() && CollUtil.isEmpty(user.getRoleList()))) {
            return;
        }
        // 仅在权限准备阶段解析一次DataScope；后续所有取数复用该SQL，避免本人查询额外要求角色权限。
        boolean hasVisibleTeam = signInMapper.hasVisibleTeam(reqVo);
        String dataScope = (String) reqVo.getParams().get("dataScope");
        // 全部权限、空授权和缺失权限均保持团队分支；复用DataScope生成器识别空集，避免回退本人放宽授权。
        reqVo.setOnlySelf(!hasVisibleTeam && dataScope != null && !dataScope.isBlank()
                && !DataScopeAspect.buildDataScopeSql(Set.of(), "r", "user_id").equals(dataScope));
    }
}
