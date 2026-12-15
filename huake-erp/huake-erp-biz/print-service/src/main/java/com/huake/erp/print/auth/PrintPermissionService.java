package com.huake.erp.print.auth;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.model.system.entity.SysFileRelated;
import com.huake.erp.print.client.QlPrintProperties;
import com.huake.erp.print.doc.PrintDocRegistry;
import com.huake.erp.print.doc.PrintLoader;
import com.huake.erp.print.payload.PrintBillInfo;
import com.huake.erp.print.payload.PrintBillService;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysMenuService;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.vo.resp.CurrUserRoleRespVo;
import com.huake.erp.user.vo.resp.SysMenuPageVo;
import com.huake.erp.user.vo.resp.SysUserAvatarVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 打印权限：与「角色权限」里勾选的按钮同一口径（SysMenuService.getUserMenuList：角色菜单 + 用户自定义菜单）。
 * 打印按钮组下四个新版按钮（用户 2026-11-09 定）：打印预览（一次一张）、查看模板是基础按钮；批量打印、设计模板是高级按钮，要单独勾选。
 * 组织总经理拥有本组织全部单据的打印与设计权限。
 * 租户管理员没有任何打印和模板权限：模板只属于组织（用户 2026-11-03 定），他也不看业务单据。
 *
 * @author kian
 * @since 2026-11-02
 */
@Slf4j
@Service
public class PrintPermissionService {

    /** 「查看模板」按钮权限后缀 */
    public static final String VIEW_SUFFIX = ":print:template:view";
    /** 「设计模板」按钮权限后缀 */
    public static final String DESIGN_SUFFIX = ":print:template:design";

    @Resource
    private SysMenuService sysMenuService;
    @Resource
    private PrintDocRegistry registry;
    @Resource
    private PrintBillService billService;
    @Resource
    private SysOrganizationService organizationService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private QlPrintProperties properties;

    /**
     * 当前用户对各单据的打印权限
     *
     * @return 打印权限
     */
    public PrintAccess access() {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Boolean.TRUE.equals(user.getIsTenantAdmin())) {
            return new PrintAccess(Map.of(), Map.of());
        }
        boolean all = user.isOrgGeneralManager();
        Set<String> perms = all ? Collections.emptySet() : sysMenuService.getUserMenuList().stream()
                .map(SysMenuPageVo::getPermission).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, String> templates = new LinkedHashMap<>();
        Map<String, Set<PrintMode>> printable = new LinkedHashMap<>();
        for (PrintLoader<?> loader : registry.all()) {
            String code = PrintDocRegistry.doc(loader).code();
            PrintBillInfo bill = billService.info(code);
            if (bill == null) {
                continue;
            }
            Set<PrintMode> modes = EnumSet.noneOf(PrintMode.class);
            for (PrintMode mode : PrintMode.values()) {
                if (all || perms.contains(mode.permission(bill.permissionPrefix()))) {
                    modes.add(mode);
                }
            }
            if (!modes.isEmpty()) {
                printable.put(code, modes);
            }
            if (all || perms.contains(bill.permissionPrefix() + DESIGN_SUFFIX)) {
                templates.put(code, PrintAccess.DESIGN);
            } else if (perms.contains(bill.permissionPrefix() + VIEW_SUFFIX)) {
                templates.put(code, PrintAccess.VIEW);
            }
        }
        return new PrintAccess(templates, printable);
    }

    /**
     * 久火云印的权限快照（结构见久火云印 server/auth/snapshot.js）：
     * 授权部分平铺（租户、组织、用户、每个单据的模板权限）；accountId 是登录账号（不参与权限）；identity 只用于右上角显示（头像、角色、所属系统的名称和 logo）。
     * ID 一律输出字符串，避免浏览器里长整数丢精度。
     *
     * @return 权限快照
     */
    public Map<String, Object> snapshot() {
        SecurityUserInfo user = SecurityUtil.getUser();
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("tenantId", String.valueOf(user.getTenantId()));
        s.put("orgId", user.getOrgId() == null ? null : String.valueOf(user.getOrgId()));
        s.put("userId", String.valueOf(user.getUserId()));
        // 登录账号：同一个人在不同租户、组织下不变（sys_user 每个组织一行），久火云印用它记「这个人」看过使用引导
        s.put("accountId", user.getAccountId() == null ? null : String.valueOf(user.getAccountId()));
        s.put("userName", user.getRealName());
        s.put("docs", access().templates());
        s.put("identity", identity(user));
        return s;
    }

    /**
     * 右上角显示用的身份（用户 2026-11-05、06 要求）：头像和组织 logo 现查（改了马上能看到）；
     * 查询出错只记日志，不影响签票（展示与授权分开，REV-0005 P1-4）
     *
     * @param user 当前用户
     * @return { avatar, roles, system: { name, logo } }
     */
    private Map<String, Object> identity(SecurityUserInfo user) {
        String avatar = user.getUserAvatarPath();
        String logo = null;
        try {
            SysUserAvatarVo vo = sysAccountService.getAvatarByUserId(user.getUserId());
            if (vo != null && CharSequenceUtil.isNotBlank(vo.getAccountAvatarPath())) {
                avatar = vo.getAccountAvatarPath();
            }
            logo = orgLogo(user.getOrgId());
        } catch (RuntimeException e) {
            log.warn("新版打印：取头像或组织 logo 失败，右上角用默认图标：{}", e.getMessage());
        }
        Map<String, Object> system = new LinkedHashMap<>();
        system.put("name", properties.getSystemName());
        system.put("logo", logo);
        Map<String, Object> identity = new LinkedHashMap<>();
        identity.put("avatar", CharSequenceUtil.blankToDefault(avatar, null));
        identity.put("roles", CollUtil.emptyIfNull(user.getRoleList()).stream()
                .filter(r -> r.getOrgId() == null || Objects.equals(r.getOrgId(), user.getOrgId()))
                .map(CurrUserRoleRespVo::getRoleName).filter(CharSequenceUtil::isNotBlank).distinct().toList());
        identity.put("system", system);
        return identity;
    }

    /**
     * 组织的企业 logo（组织设置里的「公司 logo」，没有时用页眉 logo）
     *
     * @param orgId 组织 ID
     * @return 图片地址，没有时为 null
     */
    private String orgLogo(Long orgId) {
        SysOrganization org = orgId == null ? null : organizationService.getById(orgId);
        if (org == null) {
            return null;
        }
        for (Long related : new Long[]{org.getLogoRelatedId(), org.getHeaderLogoRelatedId()}) {
            SysFileRelated file = related == null ? null : fileRelatedSearchService.getFileRelatedById(related);
            if (file != null && CharSequenceUtil.isNotBlank(file.getFilePath())) {
                return file.getFilePath();
            }
        }
        return null;
    }
}
