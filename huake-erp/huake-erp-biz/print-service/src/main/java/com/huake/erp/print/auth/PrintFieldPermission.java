package com.huake.erp.print.auth;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.entity.SysRuleFieldScheme;
import com.huake.erp.model.system.vo.resp.SysFieldSchemeModuleVo;
import com.huake.erp.model.system.vo.resp.SysFieldSchemeVo;
import com.huake.erp.model.system.vo.resp.SysFieldSimpleVo;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysRuleFieldSchemeService;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.user.service.SysRoleFieldService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 打印的字段权限（用户 2026-11-11 定）：与单据详情同一口径——用户在单据详情里看不到的字段（ERP「字段权限」按角色配置，
 * 单据详情的查看方案 sys_rule_field_scheme.scheme_type = 2），打印取数也不给。
 * 打印字段用 {@link com.huake.erp.print.schema.PrintField#guard()} 或 {@link com.huake.erp.print.schema.PrintFieldProfile}
 * 声明对应哪个字段权限；久火云印不认识字段权限，拿到什么排什么。
 * 批量打印时每张单据各取一次数，同一个人同一张单据的结果缓存在有界 LRU 缓存中 1 分钟（改了角色字段权限，最多 1 分钟后生效）。
 *
 * @author kian
 * @since 2026-11-11
 */
@Service
public class PrintFieldPermission {

    /** 单据详情的查看方案 */
    private static final int READ_SCHEME = 2;
    private static final long TTL_MS = 60 * 1000L;
    private static final long MAX_ENTRIES = 2000L;

    /** 用户 + 组织 + 单据 → 看得到的字段（没有查看方案时为空 Optional） */
    private final Cache<String, Optional<Set<String>>> cache = CacheBuilder.newBuilder()
            .maximumSize(MAX_ENTRIES)
            .expireAfterWrite(TTL_MS, TimeUnit.MILLISECONDS)
            .build();

    @Resource
    private SysRuleBillService ruleBillService;
    @Resource
    private SysRuleFieldSchemeService schemeService;
    @Resource
    private SysRoleFieldService roleFieldService;

    /**
     * 当前用户看不到的受控字段
     *
     * @param billCode 单据编码
     * @param guards   单据里受控的字段：路径 → 字段权限键（{@link com.huake.erp.print.schema.FieldGuards} 与 {@link com.huake.erp.print.schema.PrintFieldProfile}）
     * @return 看不到的字段路径；单据没有详情查看方案时都能看
     */
    public Set<String> hidden(String billCode, Map<String, String> guards) {
        if (guards == null || guards.isEmpty()) {
            return Set.of();
        }
        Set<String> visible = cachedVisibleKeys(billCode).orElse(null);
        if (visible == null) {
            return Set.of();
        }
        Set<String> out = new HashSet<>();
        guards.forEach((path, key) -> {
            if (!visible.contains(key)) {
                out.add(path);
            }
        });
        return out;
    }

    private Optional<Set<String>> cachedVisibleKeys(String billCode) {
        SecurityUserInfo user = SecurityUtil.getUser();
        String key = user.getUserId() + ":" + user.getOrgId() + ":" + billCode;
        Optional<Set<String>> hit = cache.getIfPresent(key);
        if (hit != null) {
            return hit;
        }
        Optional<Set<String>> keys = Optional.ofNullable(visibleKeys(billCode));
        cache.put(key, keys);
        return keys;
    }

    /** 当前用户在单据详情里看得到的字段（模块编码.字段编码）；没有查看方案时为 null */
    private Set<String> visibleKeys(String billCode) {
        SysRuleBill bill = ruleBillService.getOne(Wrappers.<SysRuleBill>lambdaQuery().eq(SysRuleBill::getBillCode, billCode).last("LIMIT 1"));
        if (bill == null) {
            return null;
        }
        SysRuleFieldScheme scheme = schemeService.getOne(Wrappers.<SysRuleFieldScheme>lambdaQuery()
                .eq(SysRuleFieldScheme::getBillId, bill.getId()).eq(SysRuleFieldScheme::getSchemeType, READ_SCHEME).last("LIMIT 1"));
        if (scheme == null) {
            return null;
        }
        SysFieldSchemeVo read = roleFieldService.listUserSchemeField(scheme.getMenuId(), scheme.getSchemeCode());
        Set<String> keys = new HashSet<>();
        for (SysFieldSchemeModuleVo m : CollUtil.emptyIfNull(read == null ? null : read.getModuleList())) {
            for (SysFieldSimpleVo f : CollUtil.emptyIfNull(m.getFieldList())) {
                keys.add(m.getMdlCode() + "." + f.getFieldCode());
            }
        }
        return keys;
    }
}
