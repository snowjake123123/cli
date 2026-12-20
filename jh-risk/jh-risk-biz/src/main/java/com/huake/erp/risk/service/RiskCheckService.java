package com.huake.erp.risk.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.risk.model.enums.RiskRedisKeyEnum;
import com.huake.erp.risk.model.msg.RiskErrorCode;
import com.huake.erp.risk.model.entity.RiskBrowseStat;
import com.huake.erp.risk.model.entity.RiskCaptchaRule;
import com.huake.erp.risk.model.entity.RiskEvent;
import com.huake.erp.risk.model.entity.RiskGlobalTier;
import com.huake.erp.risk.model.entity.RiskGlobalTierItem;
import com.huake.erp.risk.model.entity.RiskModule;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.resp.RiskCheckResultVo;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.risk.dao.RiskBrowseStatMapper;
import com.huake.erp.risk.dao.RiskCommonMapper;
import com.huake.erp.risk.dao.RiskEventMapper;
import com.huake.erp.risk.util.RiskSensitiveMasker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.AntPathMatcher;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 风控-浏览量判定引擎
 * <p>PRD P0 主链路：识别受控模块 → 白名单短路 → 拦截态校验 → 计数 → 梯次判定 → 拦截/通知</p>
 * <p>Redis 为主计数，异常时降级为 risk_browse_stat 直写，保证功能可用不阻断业务</p>
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Slf4j
@Service
public class RiskCheckService {

    /**
     * 路径匹配器，支持 /crm/customer/detail/** 之类的通配写法
     */
    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    /**
     * 计数 Key 中的日期格式
     */
    private static final String DATE_KEY_FORMAT = "yyyyMMdd";

    /**
     * Redis 计数 Key 中固定的业务段，用于定时落库时扫描
     */
    private static final String BROWSE_KEY_INFIX = "risk:browse:";

    /**
     * 扫描游标每批数量
     */
    private static final long SCAN_COUNT = 1000L;

    /**
     * 落库批次大小
     */
    private static final int FLUSH_BATCH = 500;

    /**
     * Redis 计数 Key 拆分后的最小段数：租户:组织:risk:browse:用户:模块:日期
     */
    private static final int BROWSE_KEY_PART_SIZE = 7;

    /**
     * 一小时毫秒数
     */
    private static final long HOUR_MILLIS = 60 * 60 * 1000L;

    @Resource
    private RiskModuleService riskModuleService;

    @Resource
    private RiskWhitelistService riskWhitelistService;

    @Resource
    private RiskLimitOverrideService riskLimitOverrideService;

    @Resource
    private RiskGlobalTierService riskGlobalTierService;

    @Resource
    private RiskNotifyService riskNotifyService;

    @Resource
    private RiskEventMapper riskEventMapper;

    @Resource
    private RiskBrowseStatMapper riskBrowseStatMapper;

    @Resource
    private RiskCommonMapper riskCommonMapper;

    @Resource
    private RiskCaptchaRuleService riskCaptchaRuleService;

    @Resource
    private RiskEventService riskEventService;

    /**
     * 判定入口：由拦截器在受控详情请求进入时调用
     * <p>任何内部异常都不会抛出，最坏情况返回放行，避免风控故障影响主业务</p>
     *
     * @param requestPath 请求路径（不含上下文）
     * @return 判定结果
     */
    public RiskCheckResultVo check(String requestPath) {
        try {
            return doCheck(requestPath);
        } catch (Exception e) {
            log.error("风控判定异常，已放行，path={}", requestPath, e);
            return RiskCheckResultVo.pass();
        }
    }

    /**
     * 只读预览：返回当前用户在该路径对应模块的浏览量与拦截状态，不累加计数
     * <p>供前端进入详情页前展示「今日剩余可浏览 N 次」提示</p>
     *
     * @param requestPath 请求路径
     * @return 判定结果
     */
    public RiskCheckResultVo preview(String requestPath) {
        try {
            // 切换账号场景风控归属原始账号（真正的操作人），而非被切换账号
            SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
            // 用户级全局拦截态：全站拦截时预览同样如实返回拦截状态，供前端倒计时展示
            Date userLockUntil = Objects.isNull(user) ? null : queryUserBlockUntil(user);
            if (ObjectUtil.isNotNull(userLockUntil)) {
                RiskCheckResultVo locked = new RiskCheckResultVo();
                locked.setMonitored(Boolean.TRUE);
                locked.setBlocked(Boolean.TRUE);
                locked.setLockUntil(userLockUntil);
                locked.setMessage(RiskErrorCode.RISK_BLOCKED_TIP.getMessage());
                return locked;
            }
            RiskModule module = matchModule(requestPath);
            if (Objects.isNull(user) || Objects.isNull(module)
                    || ObjectUtil.defaultIfNull(module.getDefaultLimit(), 0) <= 0) {
                return RiskCheckResultVo.pass();
            }
            RiskCheckResultVo result = new RiskCheckResultVo();
            result.setMonitored(Boolean.TRUE);
            result.setModuleId(module.getModuleId());
            result.setModuleName(module.getModuleName());
            if (riskWhitelistService.isWhitelisted(user.getUserId(), module.getModuleId())) {
                result.setWhitelisted(Boolean.TRUE);
                return result;
            }
            Date unlockUntil = queryUnlockWindow(user, module);
            if (ObjectUtil.isNotNull(unlockUntil)) {
                result.setUnlocked(Boolean.TRUE);
                result.setUnlockUntil(unlockUntil);
                return result;
            }
            Date lockUntil = queryBlockedUntil(user, module, result);
            if (ObjectUtil.isNotNull(lockUntil)) {
                result.setBlocked(Boolean.TRUE);
                result.setLockUntil(lockUntil);
                result.setMessage(RiskErrorCode.RISK_BLOCKED_TIP.getMessage());
            }
            int browseCount = currentCount(user, module);
            int effectiveLimit = calcEffectiveLimit(user.getUserId(), module);
            result.setBrowseCount(browseCount);
            result.setEffectiveLimit(effectiveLimit);
            result.setRemainCount(Math.max(effectiveLimit - browseCount, 0));
            return result;
        } catch (Exception e) {
            log.error("风控状态预览异常，path={}", requestPath, e);
            return RiskCheckResultVo.pass();
        }
    }

    /**
     * 只读获取当前累计浏览量
     */
    private int currentCount(SimpleUserInfo user, RiskModule module) {
        String dateKey = DateUtil.format(new Date(), DATE_KEY_FORMAT);
        try {
            String key = RiskRedisKeyEnum.RISK_BROWSE_COUNT.getRealKey(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), module.getModuleId(), dateKey);
            // GGXM-7458 D-11：计数由 INCR 写入纯数字，必须按原始 Long 读取，避免 Jackson 反序列化失败回落 DB 得 0
            Long cached = RedisUtil.strGetLong(key);
            if (ObjectUtil.isNotNull(cached)) {
                return cached.intValue();
            }
        } catch (Exception e) {
            log.warn("读取风控计数失败，回落数据库，userId={}, moduleId={}",
                    user.getUserId(), module.getModuleId(), e);
        }
        List<RiskBrowseStat> list = riskBrowseStatMapper.selectByDate(DateUtil.beginOfDay(new Date()),
                CollUtil.newArrayList(user.getUserId()), CollUtil.newArrayList(module.getModuleId()));
        return CollUtil.isEmpty(list) ? 0 : ObjectUtil.defaultIfNull(list.get(0).getBrowseCount(), 0);
    }

    /**
     * 判定主流程
     */
    private RiskCheckResultVo doCheck(String requestPath) {
        // 登出接口豁免：处于用户级全局拦截期时，任何请求（含非受控路径）都会被全站拦截，
        // 但登出必须放行，否则用户无法退出登录；网关 EXCLUDE_PATHS 仅对带 /api 前缀的
        // /api/logout 生效，登出实际转发路径为 /logout（无 /api 前缀），需在此兜底放行
        if (StrUtil.equals(requestPath, "/logout")) {
            return RiskCheckResultVo.pass();
        }
        // 切换账号场景风控归属原始账号（真正的操作人），而非被切换账号
        SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
        if (Objects.isNull(user) || ObjectUtil.isNull(user.getUserId())) {
            return RiskCheckResultVo.pass();
        }
        // 用户级全局拦截态：任意模块触发拦截后，全站所有页面（含非受控模块页面）一律拦截，直到解锁/到期
        // 放在模块匹配与白名单判定之前，保证用户改 URL 切换到主页/订单等其他页面时同样被拦截
        Date userLockUntil = queryUserBlockUntil(user);
        if (ObjectUtil.isNotNull(userLockUntil)) {
            RiskCheckResultVo locked = new RiskCheckResultVo();
            locked.setMonitored(Boolean.TRUE);
            locked.setBlocked(Boolean.TRUE);
            locked.setLockUntil(userLockUntil);
            locked.setMessage(RiskErrorCode.RISK_BLOCKED_TIP.getMessage());
            return locked;
        }
        RiskModule module = matchModule(requestPath);
        // 未纳入监控 或 默认限额为 0（PRD：0 表示不监控）直接短路放行
        if (Objects.isNull(module) || ObjectUtil.defaultIfNull(module.getDefaultLimit(), 0) <= 0) {
            return RiskCheckResultVo.pass();
        }
        RiskCheckResultVo result = new RiskCheckResultVo();
        result.setMonitored(Boolean.TRUE);
        result.setModuleId(module.getModuleId());
        result.setModuleName(module.getModuleName());

        // 白名单豁免：不计数、不拦截
        if (riskWhitelistService.isWhitelisted(user.getUserId(), module.getModuleId())) {
            result.setWhitelisted(Boolean.TRUE);
            return result;
        }

        // 已处于拦截态：直接拒绝，不计数、不弹验证
        // 模块级拦截判定放到资源级去重之前，保证拦截期内该模块下任何资源（含当日已访问/刷新过的）
        // 一律拦截，防止「被记忆打开过的详情页」刷新后绕过拦截
        Date lockUntil = queryBlockedUntil(user, module, result);
        if (ObjectUtil.isNotNull(lockUntil)) {
            result.setBlocked(Boolean.TRUE);
            result.setLockUntil(lockUntil);
            result.setMessage(RiskErrorCode.RISK_BLOCKED_TIP.getMessage());
            return result;
        }

        // 人机交互验证：对窗口期内的每一次访问（含重复打开同一客户/刷新）都计入调用次数，
        // 达到阈值即要求前端弹验证窗。放在资源级去重之前、解锁窗口判定之前：
        // 验证计数与浏览计数解耦，解锁窗口只豁免「浏览计数/梯次拦截」、不应豁免人机验证，
        // 否则解锁后再次点击客户不触发验证，需等解锁窗口过期后重新凑满阈值才弹窗
        RiskCaptchaRule captcha = riskCaptchaRuleService.getEnabledRuleByModule(module.getModuleId());
        if (Objects.nonNull(captcha) && matchChallenge(user, module, captcha, result)) {
            return result;
        }

        // 临时解锁窗口：手动解锁生效后，窗口内对该模块浏览计数与梯次拦截直接放行（不计数不拦截），
        // 避免解锁只清零计数后，下一拍 count=1 又立即命中阶梯阈值；人机交互验证不受此窗口豁免（已在上方判定）
        Date unlockUntil = queryUnlockWindow(user, module);
        if (ObjectUtil.isNotNull(unlockUntil)) {
            result.setUnlocked(Boolean.TRUE);
            result.setUnlockUntil(unlockUntil);
            return result;
        }

        // 资源级去重：同一资源（相同详情路径）当日重复访问/刷新，不累加浏览计数、不触发拦截
        // 只有访问该用户在该模块下「当日未访问过的新资源」才计入浏览量，避免刷新同一订单/同一客户就被误拦截
        if (!markFirstVisit(user, module, requestPath)) {
            int previous = currentCount(user, module);
            int effective = calcEffectiveLimit(user.getUserId(), module);
            result.setBrowseCount(previous);
            result.setEffectiveLimit(effective);
            result.setRemainCount(Math.max(effective - previous, 0));
            return result;
        }

        int browseCount = increaseCount(user, module, result);
        int effectiveLimit = calcEffectiveLimit(user.getUserId(), module);
        result.setBrowseCount(browseCount);
        result.setEffectiveLimit(effectiveLimit);
        result.setRemainCount(Math.max(effectiveLimit - browseCount, 0));

        RiskGlobalTier tier = riskGlobalTierService.loadEnabledTier();
        if (Objects.isNull(tier) || CollUtil.isEmpty(tier.getItems())) {
            // 未启用梯次：仅做浏览量统计
            return result;
        }
        RiskGlobalTierItem hitItem = matchHighestTier(tier, browseCount, effectiveLimit);
        if (Objects.isNull(hitItem)) {
            return result;
        }
        result.setTierName(hitItem.getTierName());
        result.setHandleType(hitItem.getHandleType());
        boolean block = RiskEnums.HandleType.containsBlock(hitItem.getHandleType());
        if (block) {
            Date until = calcLockUntil(hitItem, tier, new Date());
            result.setBlocked(Boolean.TRUE);
            result.setLockUntil(until);
            result.setMessage(RiskErrorCode.RISK_BLOCKED_TIP.getMessage());
            writeBlockStatus(user, module, until);
        }
        // 同一梯次当日只产生一次事件与一次通知
        if (markTierFirstHit(user, module, hitItem)) {
            Long eventId = createEvent(user, module, tier, hitItem, browseCount, effectiveLimit, result);
            result.setEventId(eventId);
        }
        return result;
    }

    /**
     * 根据请求路径匹配受控模块
     * <p>父子级菜单模块可能同时命中同一请求（如 供应管理 > 采购单据 > 工厂发货单 的 request_path 互相包含），
     * 按「子级优先」取优：菜单层级越深（子级）优先级越高；同层时显式配置明细路径的优先；
     * 再同则 module_id 小（先创建）优先。仅返回最优模块，未命中返回 null。</p>
     *
     * @param requestPath 请求路径
     * @return 匹配到的模块，未匹配返回 null
     */
    public RiskModule matchModule(String requestPath) {
        if (StrUtil.isBlank(requestPath)) {
            return null;
        }
        // 权限预检接口（如 /crm/custom/base/auth/check/detail/{id}）不纳入风控监控与计数：
        // 前端打开详情时会先发权限预检、再发详情请求，若预检也计数，一次点击会累计 2 次，
        // 导致「配置阈值 N 实际 N/2 次点击就触发验证」，且同拍内预检触发验证弹窗(16896)、
        // 详情触发梯次拦截(16895)，两个弹窗同时出现。预检仅做权限校验不返回业务数据，
        // 真正的数据访问由详情接口承载并计数，排除预检不影响风控有效性
        if (requestPath.contains("/auth/check/")) {
            return null;
        }
        List<RiskModule> modules = riskModuleService.listMonitoredModules();
        if (CollUtil.isEmpty(modules)) {
            return null;
        }
        RiskModule best = null;
        int bestDepth = -1;
        for (RiskModule module : modules) {
            boolean matched = matchModulePath(module, requestPath);
            if (!matched) {
                continue;
            }
            int depth = ObjectUtil.defaultIfNull(module.getMenuDepth(), 0);
            if (best == null || betterModule(module, depth, best, bestDepth)) {
                best = module;
                bestDepth = depth;
            }
        }
        return best;
    }

    /**
     * 判断模块是否覆盖请求路径（GGXM-7458 RQ-13）。
     *
     * <p>明细路径优先；明细路径未命中时再按关联菜单路径匹配。原实现只要配置了 detail_paths
     * 就完全忽略菜单路径，导致同一模块的列表/其他页面路径无法命中而被判定为未受控。</p>
     *
     * @param module      受控模块
     * @param requestPath 请求路径
     * @return true 表示命中
     */
    private boolean matchModulePath(RiskModule module, String requestPath) {
        if (StrUtil.isNotBlank(module.getDetailPaths())
                && matchDetailPaths(module.getDetailPaths(), requestPath)) {
            return true;
        }
        return StrUtil.isNotBlank(module.getMenuPath())
                && matchMenuPrefix(module.getMenuPath(), requestPath);
    }

    /**
     * 按配置的明细路径（逗号分隔）逐条匹配请求路径
     */
    private boolean matchDetailPaths(String detailPaths, String requestPath) {
        for (String pattern : StrUtil.split(detailPaths, StrUtil.C_COMMA)) {
            String trimmed = StrUtil.trim(pattern);
            if (StrUtil.isBlank(trimmed)) {
                continue;
            }
            if (PATH_MATCHER.match(trimmed, requestPath) || requestPath.startsWith(trimmed)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判定候选模块是否优于当前最优模块（子级优先）
     *
     * @param candidate   候选模块
     * @param depth       候选模块菜单层级深度
     * @param current     当前最优模块
     * @param currentDepth 当前最优模块菜单层级深度（best==null 时不调用）
     */
    private boolean betterModule(RiskModule candidate, int depth, RiskModule current, int currentDepth) {
        if (depth != currentDepth) {
            return depth > currentDepth;
        }
        // 深度相同：显式配置了明细路径的（更精确）优先于仅按菜单路径回退的
        boolean candExact = StrUtil.isNotBlank(candidate.getDetailPaths());
        boolean curExact = StrUtil.isNotBlank(current.getDetailPaths());
        if (candExact != curExact) {
            return candExact;
        }
        // 深度、配置方式均相同：先创建的模块（module_id 小）优先
        return ObjectUtil.defaultIfNull(candidate.getModuleId(), Long.MAX_VALUE)
                < ObjectUtil.defaultIfNull(current.getModuleId(), Long.MAX_VALUE);
    }

    /**
     * 按关联菜单接口地址前缀匹配请求路径，用于「详情路径留空时匹配该菜单全部路径」
     * <p>菜单路径可能为父级/顶级汇总的多路径（逗号分隔，如 /biz/a/**,/biz/b/**），
     * 需逐条匹配。优先用 AntPathMatcher 处理通配（/xxx/** 匹配 /xxx/detail/123），
     * 匹配不上再退化为前缀匹配：剥离尾部通配符(/**, /*, /)后做带路径边界的前缀匹配，
     * 避免误匹配 /biz/plan/getXxx</p>
     */
    private boolean matchMenuPrefix(String menuPath, String requestPath) {
        if (StrUtil.isBlank(menuPath) || StrUtil.isBlank(requestPath)) {
            return false;
        }
        for (String pattern : StrUtil.split(menuPath, StrUtil.C_COMMA)) {
            String trimmed = StrUtil.trim(pattern);
            if (StrUtil.isBlank(trimmed)) {
                continue;
            }
            // 1) 优先 AntPathMatcher 通配匹配，处理 /xxx/** 等带通配符路径
            if (PATH_MATCHER.match(trimmed, requestPath)) {
                return true;
            }
            // 2) 退化前缀匹配：剥离尾部通配符后做边界前缀匹配（兼容不带通配符的基础路径）
            String normalizedMenu = stripTrailingWildcard(trimmed);
            if (StrUtil.isBlank(normalizedMenu)) {
                continue;
            }
            if (!requestPath.startsWith(normalizedMenu)) {
                continue;
            }
            int len = normalizedMenu.length();
            if (requestPath.length() == len) {
                return true;
            }
            if (requestPath.charAt(len) == '/') {
                return true;
            }
        }
        return false;
    }

    /**
     * 剥离路径尾部通配符/斜杠：/a/** -> /a ; /a/* -> /a ; /a/ -> /a
     */
    private String stripTrailingWildcard(String path) {
        String p = StrUtil.trim(path);
        while (p.endsWith("/**") || p.endsWith("/*") || p.endsWith("/")) {
            if (p.endsWith("/**")) {
                p = p.substring(0, p.length() - 3);
            } else if (p.endsWith("/*")) {
                p = p.substring(0, p.length() - 2);
            } else {
                p = p.substring(0, p.length() - 1);
            }
            p = StrUtil.trim(p);
        }
        return p;
    }

    /**
     * 查询当前是否处于拦截态
     * <p>优先读 Redis；Redis 异常时回落 DB 查询 BLOCKED 事件</p>
     *
     * @return 锁定到期时间，未被拦截返回 null
     */
    private Date queryBlockedUntil(SimpleUserInfo user, RiskModule module, RiskCheckResultVo result) {
        Date now = new Date();
        try {
            String key = RiskRedisKeyEnum.RISK_BLOCK_STATUS.getRealKey(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), module.getModuleId());
            Long cached = RedisUtil.strGetLong(key);
            if (ObjectUtil.isNull(cached)) {
                return null;
            }
            Date until = new Date(cached);
            if (until.after(now)) {
                return until;
            }
            RedisUtil.delete(key);
            return null;
        } catch (Exception e) {
            log.warn("风控拦截态读取 Redis 失败，降级查询数据库，userId={}, moduleId={}",
                    user.getUserId(), module.getModuleId(), e);
            result.setDegrade(Boolean.TRUE);
            RiskEvent event = riskEventMapper.selectBlockingEvent(user.getUserId(), module.getModuleId(), now);
            return Objects.isNull(event) ? null : ObjectUtil.defaultIfNull(event.getLockUntil(), DateUtil.endOfDay(now));
        }
    }

    /**
     * 查询当前是否处于临时解锁窗口
     * <p>手动解锁（含临时解锁 1 小时 / 4 小时 / 今日）会写入窗口标记。窗口有效期内对该模块
     * <b>直接放行，不累加计数、不触发拦截</b>，直至窗口到期。这正是解决「解锁后下一拍立刻又被拦截」的关键：
     * 解锁只清 0 计数，而绝对值梯次触发值=1 时，下一拍 count=1 又会命中阈值，故必须用窗口期短路放行。</p>
     *
     * @return 解锁到期时间，不在窗口内返回 null
     */
    private Date queryUnlockWindow(SimpleUserInfo user, RiskModule module) {
        Date now = new Date();
        try {
            String key = RiskRedisKeyEnum.RISK_UNLOCK_WINDOW.getRealKey(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), module.getModuleId());
            Long cached = RedisUtil.strGetLong(key);
            if (ObjectUtil.isNull(cached)) {
                return null;
            }
            Date until = new Date(cached);
            if (until.after(now)) {
                return until;
            }
            // 已过期，主动清理避免残留
            RedisUtil.delete(key);
            return null;
        } catch (Exception e) {
            log.warn("风控解锁窗口读取失败，降级视为不在窗口内，userId={}, moduleId={}",
                    user.getUserId(), module.getModuleId(), e);
            return null;
        }
    }

    /**
     * 浏览计数自增
     * <p>Redis 正常：INCR 并设置 26 小时过期，由定时任务批量落库；Redis 异常：直接写 DB 累加</p>
     *
     * @return 当前累计浏览量
     */
    private int increaseCount(SimpleUserInfo user, RiskModule module, RiskCheckResultVo result) {
        String dateKey = DateUtil.format(new Date(), DATE_KEY_FORMAT);
        try {
            String key = RiskRedisKeyEnum.RISK_BROWSE_COUNT.getRealKey(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), module.getModuleId(), dateKey);
            Long count = RedisUtil.strIncrement(key);
            if (ObjectUtil.isNull(count)) {
                throw new IllegalStateException("redis incr return null");
            }
            if (count == 1L) {
                RedisUtil.setExpireByKey(key, RiskRedisKeyEnum.RISK_BROWSE_COUNT.getExpire());
            }
            return count.intValue();
        } catch (Exception e) {
            log.warn("风控计数写 Redis 失败，降级写库，userId={}, moduleId={}",
                    user.getUserId(), module.getModuleId(), e);
            result.setDegrade(Boolean.TRUE);
            return increaseCountByDb(user, module);
        }
    }

    /**
     * 降级链路：直接写 risk_browse_stat 累加并回读
     */
    private int increaseCountByDb(SimpleUserInfo user, RiskModule module) {
        Date today = DateUtil.beginOfDay(new Date());
        try {
            RiskBrowseStat stat = new RiskBrowseStat();
            stat.setStatId(IdWorker.getId());
            stat.setUserId(user.getUserId());
            stat.setModuleId(module.getModuleId());
            stat.setStatDate(today);
            stat.setBrowseCount(1);
            stat.setOrgId(user.getOrgId());
            stat.setTenantId(user.getTenantId());
            stat.setCreateBy(user.getUserId());
            stat.setUpdateBy(user.getUserId());
            riskBrowseStatMapper.increaseCount(stat);
            List<RiskBrowseStat> list = riskBrowseStatMapper.selectByDate(today,
                    CollUtil.newArrayList(user.getUserId()), CollUtil.newArrayList(module.getModuleId()));
            return CollUtil.isEmpty(list) ? 1 : ObjectUtil.defaultIfNull(list.get(0).getBrowseCount(), 1);
        } catch (Exception e) {
            log.error("风控计数降级写库失败，userId={}, moduleId={}", user.getUserId(), module.getModuleId(), e);
            return 0;
        }
    }

    /**
     * 计算生效限额：覆盖限额优先于模块默认限额（未配置覆盖时回落模块默认）；
     * 多个命中的覆盖（多部门/多角色/用户单独覆盖）取最大，由 SQL 一次性算好
     */
    private int calcEffectiveLimit(Long userId, RiskModule module) {
        int defaultLimit = ObjectUtil.defaultIfNull(module.getDefaultLimit(), 0);
        try {
            // SQL 返回的即「覆盖优先」的生效限额：有覆盖取覆盖最大值，无覆盖回落模块默认
            return riskLimitOverrideService.selectEffectiveLimit(userId, module.getModuleId());
        } catch (Exception e) {
            log.warn("查询覆盖限额失败，回落模块默认限额，userId={}, moduleId={}", userId, module.getModuleId(), e);
            return defaultLimit;
        }
    }

    /**
     * 匹配命中的最高梯次（浏览量已超过阈值的梯次中阈值最大的一条）
     * <p>判定为「超过阈值」即 strict >：浏览量等于配置量时算作已达上限但未超额，
     * 需超过配置量（第 N+1 次）才触发提醒/拦截，避免早触发一次</p>
     */
    private RiskGlobalTierItem matchHighestTier(RiskGlobalTier tier, int browseCount, int effectiveLimit) {
        RiskGlobalTierItem hit = null;
        int hitThreshold = 0;
        for (RiskGlobalTierItem item : tier.getItems()) {
            int threshold = RiskGlobalTierService.calcActualThreshold(item, effectiveLimit);
            if (browseCount > threshold && threshold >= hitThreshold) {
                hit = item;
                hitThreshold = threshold;
            }
        }
        if (ObjectUtil.isNotNull(hit)) {
            hit.setActualThreshold(hitThreshold);
        }
        return hit;
    }

    /**
     * 标记梯次当日首次命中
     * <p>Redis SETNX 去重；Redis 异常时回落 DB 当日事件数判断</p>
     *
     * @return true-首次命中需产生事件
     */
    private boolean markTierFirstHit(SimpleUserInfo user, RiskModule module, RiskGlobalTierItem item) {
        String dateKey = DateUtil.format(new Date(), DATE_KEY_FORMAT);
        try {
            String key = RiskRedisKeyEnum.RISK_TIER_HIT.getRealKey(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), module.getModuleId(), item.getItemId(), dateKey);
            Boolean first = RedisUtil.strSetIfAbsent(key, System.currentTimeMillis(),
                    RiskRedisKeyEnum.RISK_TIER_HIT.getExpire());
            return Boolean.TRUE.equals(first);
        } catch (Exception e) {
            log.warn("梯次命中去重读写 Redis 失败，降级查库，userId={}, itemId={}",
                    user.getUserId(), item.getItemId(), e);
            return riskEventMapper.countTodayTierEvent(user.getUserId(), module.getModuleId(),
                    item.getItemId(), DateUtil.beginOfDay(new Date())) == 0;
        }
    }

    /**
     * 写入模块级拦截态
     * <p>同时写入用户级全局拦截态：任一模块触发拦截后，该用户全站所有页面均拦截。
     * 用户级拦截到期时间取「模块级锁定的最晚到期时间」，避免先到期的模块覆盖全站拦截时长。</p>
     */
    private void writeBlockStatus(SimpleUserInfo user, RiskModule module, Date lockUntil) {
        try {
            String key = RiskRedisKeyEnum.RISK_BLOCK_STATUS.getRealKey(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), module.getModuleId());
            long seconds = Math.max((lockUntil.getTime() - System.currentTimeMillis()) / 1000L, 1L);
            RedisUtil.strSet(key, lockUntil.getTime(), seconds);
            writeUserBlockStatus(user, lockUntil);
        } catch (Exception e) {
            log.warn("写入风控拦截态失败，userId={}, moduleId={}", user.getUserId(), module.getModuleId(), e);
        }
    }

    /**
     * 写入用户级全局拦截状态
     * <p>到期时间取已有值与新值中较晚者，防止较短锁定的模块覆盖较长的全站拦截时长</p>
     */
    private void writeUserBlockStatus(SimpleUserInfo user, Date lockUntil) {
        try {
            String userKey = RiskRedisKeyEnum.RISK_USER_BLOCK_STATUS.getRealKey(user.getTenantId(), user.getOrgId(),
                    user.getUserId());
            long newUntil = lockUntil.getTime();
            try {
                Long cached = RedisUtil.strGetLong(userKey);
                if (ObjectUtil.isNotNull(cached)) {
                    if (cached > newUntil) {
                        newUntil = cached;
                    }
                }
            } catch (Exception ignore) {
                // 读取已有值失败时直接用新值
            }
            long seconds = Math.max((newUntil - System.currentTimeMillis()) / 1000L, 1L);
            RedisUtil.strSet(userKey, newUntil, seconds);
        } catch (Exception e) {
            log.warn("写入风控用户级全局拦截态失败，userId={}", user.getUserId(), e);
        }
    }

    /**
     * 查询用户级全局拦截状态
     * <p>模块触发拦截后写入用户级拦截标记；期间该用户全站所有页面（含非受控模块页面）一律拦截</p>
     *
     * @return 锁定到期时间，未拦截返回 null
     */
    private Date queryUserBlockUntil(SimpleUserInfo user) {
        Date now = new Date();
        try {
            String userKey = RiskRedisKeyEnum.RISK_USER_BLOCK_STATUS.getRealKey(user.getTenantId(), user.getOrgId(),
                    user.getUserId());
            Long cached = RedisUtil.strGetLong(userKey);
            if (ObjectUtil.isNull(cached)) {
                return null;
            }
            Date until = new Date(cached);
            if (until.after(now)) {
                return until;
            }
            RedisUtil.delete(userKey);
            return null;
        } catch (Exception e) {
            log.warn("风控用户级全局拦截态读取失败，降级放行，userId={}", user.getUserId(), e);
            return null;
        }
    }

    /**
     * 计算锁定到期时间
     * <p>FORCE：强制 N 小时；DAWN / 其他：当日 24 点；FOLLOW_GLOBAL：跟随全局策略</p>
     */
    private Date calcLockUntil(RiskGlobalTierItem item, RiskGlobalTier tier, Date now) {
        String policy = item.getLockPolicy();
        Integer hours = item.getLockHours();
        if (StrUtil.isBlank(policy) || RiskEnums.LockPolicy.FOLLOW_GLOBAL.getValue().equals(policy)) {
            policy = ObjectUtil.isNull(tier) ? RiskEnums.LockPolicy.DAWN.getValue()
                    : StrUtil.blankToDefault(tier.getUnlockPolicy(), RiskEnums.LockPolicy.DAWN.getValue());
            hours = ObjectUtil.isNull(tier) ? null : tier.getForceUnlockHours();
        }
        if (RiskEnums.LockPolicy.FORCE.getValue().equals(policy) && ObjectUtil.isNotNull(hours) && hours > 0) {
            return new Date(now.getTime() + hours * HOUR_MILLIS);
        }
        return DateUtil.endOfDay(now);
    }

    /**
     * 生成风控事件并按需通知
     *
     * @return 事件ID
     */
    private Long createEvent(SimpleUserInfo user, RiskModule module, RiskGlobalTier tier,
                             RiskGlobalTierItem item, int browseCount, int effectiveLimit,
                             RiskCheckResultVo result) {
        RiskEvent event = new RiskEvent();
        event.setEventId(IdWorker.getId());
        event.setUserId(user.getUserId());
        // GGXM-7458 D-13：姓名可能混入手机号/邮箱，入库前先清洗，避免进入审计与通知链路
        String safeUserName = RiskSensitiveMasker.maskText(user.getRealName());
        event.setUserName(safeUserName);
        event.setUserNo(user.getUserNo());
        fillDept(event);
        event.setModuleId(module.getModuleId());
        event.setModuleName(module.getModuleName());
        event.setTierItemId(item.getItemId());
        event.setTierName(item.getTierName());
        event.setTriggerType(item.getTriggerType());
        event.setTriggerValue(item.getTriggerValue());
        event.setEffectiveLimit(effectiveLimit);
        event.setActualThreshold(ObjectUtil.defaultIfNull(item.getActualThreshold(), 0));
        event.setHitCount(browseCount);
        event.setHandleType(item.getHandleType());
        event.setStatus(Boolean.TRUE.equals(result.getBlocked())
                ? RiskEnums.EventStatus.BLOCKED.getValue()
                : RiskEnums.EventStatus.NOTIFY_ONLY.getValue());
        event.setLockUntil(result.getLockUntil());
        event.setDegradeFlag(Boolean.TRUE.equals(result.getDegrade()) ? 1 : 0);
        event.setTriggerTime(new Date());
        event.setOrgId(user.getOrgId());
        event.setTenantId(user.getTenantId());
        event.setCreateBy(user.getUserId());
        event.setCreateName(safeUserName);
        event.setUpdateBy(user.getUserId());
        // 逻辑删除字段必须显式置 0：BaseModel.deleteFlag 未配置 @TableLogic 自动填充，
        // 而 risk_event.delete_flag 为 NOT NULL，不设置会导致 INSERT 报 delete_flag 不能为 null
        event.setDeleteFlag(0);
        riskNotifyService.fillAndPush(event, item, tier);
        riskEventMapper.insert(event);
        return event.getEventId();
    }

    /**
     * 填充部门快照
     */
    private void fillDept(RiskEvent event) {
        try {
            Map<String, Object> dept = riskCommonMapper.selectUserDept(event.getUserId());
            if (CollUtil.isEmpty(dept)) {
                return;
            }
            Object deptId = dept.get("deptId");
            if (ObjectUtil.isNotNull(deptId)) {
                event.setDeptId(Long.valueOf(String.valueOf(deptId)));
            }
            Object deptName = dept.get("deptName");
            if (ObjectUtil.isNotNull(deptName)) {
                event.setDeptName(String.valueOf(deptName));
            }
        } catch (Exception e) {
            log.warn("填充风控事件部门快照失败，userId={}", event.getUserId(), e);
        }
    }

    /**
     * 标记某资源当日首次访问
     * <p>以「用户+模块+日期」为 Hash，field 为具体详情路径。用 putIfAbsent 原子判断：
     * true=新资源首次访问，应累加计数；false=当日已访问过（重复/刷新），应短路放行。</p>
     * <p>GGXM-7458 RISK-03：网页详情路径若能归一出业务档案键（如 {@code archive:customer:123}），
     * 同时登记该 field，使网页与 CLI 对同一档案共用去重集合；CLI 已访问过的档案在网页侧不再重复计数。</p>
     * <p>Redis 异常时降级返回 true（按首次处理，走原累加逻辑），保证功能可用不阻断业务</p>
     *
     * @return true-首次访问，应计数；false-重复访问，应短路
     */
    private boolean markFirstVisit(SimpleUserInfo user, RiskModule module, String requestPath) {
        String dateKey = DateUtil.format(new Date(), DATE_KEY_FORMAT);
        try {
            String key = RiskRedisKeyEnum.RISK_BROWSE_RESOURCE.getRealKey(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), module.getModuleId(), dateKey);
            String archiveField = archiveFieldOf(requestPath);
            if (StrUtil.isNotBlank(archiveField)) {
                Boolean archiveFirst = RedisUtil.hashPutIfAbsent(key, archiveField, 1L);
                if (!Boolean.TRUE.equals(archiveFirst)) {
                    // 该档案当日已由网页或 CLI 访问过（跨端归一键命中）
                    return false;
                }
                RedisUtil.hashPutIfAbsent(key, requestPath, 1L);
                RedisUtil.setExpireByKey(key, RiskRedisKeyEnum.RISK_BROWSE_RESOURCE.getExpire());
                return true;
            }
            Boolean first = RedisUtil.hashPutIfAbsent(key, requestPath, 1L);
            if (Boolean.TRUE.equals(first)) {
                RedisUtil.setExpireByKey(key, RiskRedisKeyEnum.RISK_BROWSE_RESOURCE.getExpire());
            }
            return Boolean.TRUE.equals(first);
        } catch (Exception e) {
            log.warn("资源访问去重判断失败，按首次处理，path={}", requestPath, e);
            return true;
        }
    }

    /**
     * 将网页详情路径归一为业务档案去重 field（GGXM-7458 RISK-03）。
     *
     * @param requestPath 网页请求路径
     * @return 形如 {@code archive:customer:123} 的 field；无法归一返回 null
     */
    private String archiveFieldOf(String requestPath) {
        if (StrUtil.isBlank(requestPath) || requestPath.startsWith(CLI_ARCHIVE_FIELD_PREFIX)) {
            return null;
        }
        for (ArchivePathRule rule : archivePathRules()) {
            if (!requestPath.startsWith(rule.prefix())) {
                continue;
            }
            String remainder = StrUtil.removePrefix(requestPath.substring(rule.prefix().length()), "/");
            String id = StrUtil.subAfter(remainder, "/", true);
            if (StrUtil.isNotBlank(id) && StrUtil.isNumeric(id)) {
                return CLI_ARCHIVE_FIELD_PREFIX + rule.type() + ":" + id;
            }
        }
        return null;
    }

    /**
     * 解析归一键规则配置（懒加载，格式 {@code 路径前缀=档案类型}，逗号分隔）。
     *
     * @return 规则列表
     */
    private List<ArchivePathRule> archivePathRules() {
        List<ArchivePathRule> cached = archivePathRules;
        if (cached != null) {
            return cached;
        }
        synchronized (this) {
            if (archivePathRules == null) {
                List<ArchivePathRule> rules = new ArrayList<>();
                for (String item : StrUtil.split(archivePathRuleConfig, StrUtil.C_COMMA)) {
                    String rule = StrUtil.trim(item);
                    int split = rule.indexOf('=');
                    if (split <= 0 || split == rule.length() - 1) {
                        continue;
                    }
                    String prefix = StrUtil.trim(rule.substring(0, split));
                    String type = StrUtil.trim(rule.substring(split + 1));
                    if (StrUtil.isNotBlank(prefix) && StrUtil.isNotBlank(type)) {
                        rules.add(new ArchivePathRule(prefix, type));
                    }
                }
                archivePathRules = rules;
            }
            return archivePathRules;
        }
    }

    /**
     * 人机交互验证判定：累加用户在该模块下的挑战计数，达到阈值返回 true（result 已标记 challengeRequired）
     * <p>命中阈值时除了写挑战计数，还会写一条 PENDING_CHALLENGE 事件供后台审计与追踪</p>
     * <p>任何内部异常都视为未命中，由 result.setDegrade(true) 让上游兜底放行</p>
     */
    private boolean matchChallenge(SimpleUserInfo user, RiskModule module, RiskCaptchaRule rule, RiskCheckResultVo result) {
        try {
            long count = riskCaptchaRuleService.increaseChallengeCount(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), rule);
            if (count >= rule.getThresholdCount()) {
                // 命中阈值即重置计数：让验证按「窗口期内每满 N 次访问触发一次」的节奏运行。
                // 若只累加不清零，触发弹窗后计数保留为阈值，后续每一次访问都 >= 阈值，
                // 会导致每个请求都弹验证窗；清零后从 1 重新累计，达到阈值时才再次弹窗
                riskCaptchaRuleService.clearChallengeCount(user.getTenantId(), user.getOrgId(),
                        user.getUserId(), rule.getModuleId());
                result.setChallengeRequired(Boolean.TRUE);
                result.setChallengeType(rule.getChallengeType());
                result.setChallengeMessage(String.format("您对该模块的访问频率过高，请在弹窗中完成%s后继续操作",
                        RiskEnums.ChallengeType.of(rule.getChallengeType()).getDesc()));
                // 异步写一条 PENDING_CHALLENGE 事件；失败不影响弹验证主链路
                try {
                    riskEventService.createPendingChallengeEvent(user, module, rule);
                } catch (Exception e) {
                    log.warn("写人机验证待验证事件失败，userId={}, moduleId={}", user.getUserId(), rule.getModuleId(), e);
                }
                return true;
            }
            return false;
        } catch (Exception e) {
            log.warn("挑战判定异常，降级放行 userId={} moduleId={}", user.getUserId(), rule.getModuleId(), e);
            result.setDegrade(Boolean.TRUE);
            return false;
        }
    }

    /**
     * 验证通过回调（verify 接口调用）
     * <p>清零该用户在该模块下的挑战计数；查当天 PENDING_CHALLENGE event 置为 CHALLENGE_PASSED</p>
     */
    public void verifyChallenge(SimpleUserInfo user, Long moduleId) {
        if (Objects.isNull(user) || Objects.isNull(moduleId)) {
            return;
        }
        try {
            riskCaptchaRuleService.clearChallengeCount(user.getTenantId(), user.getOrgId(), user.getUserId(), moduleId);
            // 验证通过后前端会重放被拦截的原请求，重放同样计入调用次数；
            // 预置 -1 抵扣重放那次计数，保证「每满 N 次真实访问触发一次」而非每 N-1 次
            riskCaptchaRuleService.creditChallengeCount(user.getTenantId(), user.getOrgId(),
                    user.getUserId(), moduleId);
        } catch (Exception e) {
            log.warn("清零挑战计数失败 userId={} moduleId={}", user.getUserId(), moduleId, e);
        }
        try {
            riskEventService.markChallengePassed(user, moduleId);
        } catch (Exception e) {
            log.warn("标记挑战通过事件失败 userId={} moduleId={}", user.getUserId(), moduleId, e);
        }
    }

    /**
     * 验证通过：清零用户在该模块下的挑战计数，供 verify 接口调用
     */
    public void clearChallengeCount(Long userId, Long moduleId) {
        try {
            // 切换账号场景风控归属原始账号，验证计数清零也应对原始账号
            SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
            if (Objects.isNull(user) || Objects.isNull(moduleId)) {
                return;
            }
            riskCaptchaRuleService.clearChallengeCount(user.getTenantId(), user.getOrgId(), user.getUserId(), moduleId);
        } catch (Exception e) {
            log.warn("清零挑战计数失败 userId={} moduleId={}", userId, moduleId, e);
        }
    }

    /**
     * 将 Redis 中的浏览计数批量落库
     * <p>由定时任务调用（建议 5-10 分钟一次 + 每日 23:55 收口一次）</p>
     *
     * @return 落库条数
     */
    public int flushCountToDb() {
        Set<String> keys;
        try {
            keys = RedisUtil.getScanKeys(BROWSE_KEY_INFIX, RedisUtil.LikeType.ALL, SCAN_COUNT);
        } catch (Exception e) {
            log.error("扫描风控计数 Key 失败", e);
            return 0;
        }
        if (CollUtil.isEmpty(keys)) {
            return 0;
        }
        int total = 0;
        List<List<String>> partitions = CollUtil.split(new ArrayList<>(keys), FLUSH_BATCH);
        for (List<String> partition : partitions) {
            List<Object> values = RedisUtil.strBatchGet(partition);
            List<RiskBrowseStat> stats = new ArrayList<>(partition.size());
            for (int i = 0; i < partition.size(); i++) {
                RiskBrowseStat stat = parseStat(partition.get(i), CollUtil.get(values, i));
                if (ObjectUtil.isNotNull(stat)) {
                    stats.add(stat);
                }
            }
            if (CollUtil.isNotEmpty(stats)) {
                total += riskBrowseStatMapper.batchUpsert(stats);
            }
        }
        return total;
    }

    /**
     * 解析计数 Key 为统计实体
     * <p>Key 结构：租户ID:组织ID:risk:browse:用户ID:模块ID:日期</p>
     */
    private RiskBrowseStat parseStat(String key, Object value) {
        try {
            if (ObjectUtil.isNull(value)) {
                return null;
            }
            List<String> parts = StrUtil.split(key, ':');
            if (parts.size() < BROWSE_KEY_PART_SIZE) {
                return null;
            }
            int size = parts.size();
            RiskBrowseStat stat = new RiskBrowseStat();
            stat.setStatId(IdWorker.getId());
            stat.setTenantId(Long.valueOf(parts.get(0)));
            stat.setOrgId(Long.valueOf(parts.get(1)));
            stat.setUserId(Long.valueOf(parts.get(size - 3)));
            stat.setModuleId(Long.valueOf(parts.get(size - 2)));
            stat.setStatDate(DateUtil.parse(parts.get(size - 1), DATE_KEY_FORMAT));
            stat.setBrowseCount(Integer.valueOf(String.valueOf(value)));
            stat.setCreateBy(0L);
            stat.setUpdateBy(0L);
            return stat;
        } catch (Exception e) {
            log.warn("解析风控计数 Key 失败，key={}", key, e);
            return null;
        }
    }

    // ==================== CLI/Agent 渠道计量（GGXM-7458） ====================

    /**
     * CLI 档案去重 Hash field 前缀，与网页请求路径 field 共存于同一资源指纹集合，
     * 使同一业务档案在网页与 CLI 之间共享当日去重与浏览计数。
     */
    private static final String CLI_ARCHIVE_FIELD_PREFIX = "archive:";

    /**
     * 网页路径 → 业务档案类型 的归一键规则（GGXM-7458 RISK-03）。
     *
     * <p>网页当前以请求路径作为去重 field，CLI 以 {@code archive:{类型}:{ID}} 作为 field，
     * 同一档案跨端访问会被计成两个资源。这里为常见详情路径补记归一键 field，使网页与 CLI 共用
     * 同一去重集合；格式 {@code 路径前缀=档案类型,...}，取路径末段数字作为档案 ID。</p>
     *
     * <p>未配置或路径末段不是数字时不补记，网页行为与原来一致；模块/路径差异较大的组织可通过
     * {@code risk.archive.path-rules} 覆盖（待联调确认后校准）。</p>
     */
    @Value("${risk.archive.path-rules:/crm/custom/base/detail/=customer,/crm/customer/detail/=customer,"
            + "/bp/supplier/archives/get/=supplier,/bp/supplier/detail/=supplier,"
            + "/product/base/detail/=product,/product/detail/=product,"
            + "/mail/box/detail/=mail,/mail/detail/=mail}")
    private String archivePathRuleConfig;

    /**
     * 解析后的归一键规则缓存。
     */
    private volatile List<ArchivePathRule> archivePathRules;

    /**
     * 网页路径归一键规则。
     *
     * @param prefix 路径前缀
     * @param type   档案类型（与 CLI archiveKey 前缀一致）
     */
    private record ArchivePathRule(String prefix, String type) {
    }

    /**
     * CLI 路径别名规则（GGXM-7458 D-12）：{@code CLI路径前缀=网页路径前缀,...}。
     *
     * <p>CLI 列表接口以业务路径（如 {@code /crm/customer/page}）上报，而风控模块按网页菜单/明细路径
     * （如 {@code /crm/custom/base/**}）配置，导致列表路径解析不到模块而被当作未受控放行。
     * 这里在不改变原有匹配的前提下，仅当原路径匹配不到模块时用别名重试一次。</p>
     *
     * <p>覆盖客户/供货商/产品/邮件四类 CLI 列表路径（RQ-13）；别名仅用于把 CLI 接口归入对应受控模块，
     * 不改变详情/列表的计量口径。其他组织的路径差异可通过 {@code risk.cli.path-aliases} 覆盖。</p>
     */
    @Value("${risk.cli.path-aliases:/crm/customer=/crm/custom/base,"
            + "/bp/supplier/page=/bp/supplier/archives/get,"
            + "/product/page=/product/base/detail,"
            + "/mail/page=/mail/box/detail,/mail/search=/mail/box/detail}")
    private String cliPathAliasConfig;

    /**
     * 解析 CLI 计量对应的受控模块。
     * <p>优先按 moduleId 精确查询并做组织/启用/限额校验；未传 moduleId 时按逻辑路径复用网页匹配。
     * 未配置、已停用或默认限额为 0（不监控）时返回 null，调用方按“不受控”放行。</p>
     *
     * @param moduleId   模块ID，可空
     * @param requestUri 逻辑资源路径，moduleId 为空时使用
     * @param user       当前风控归属用户（含租户/组织）
     * @return 受控模块；不受控返回 null
     */
    public RiskModule resolveCliModule(Long moduleId, String requestUri, SimpleUserInfo user) {
        if (Objects.nonNull(moduleId)) {
            RiskModule module = riskModuleService.getById(moduleId);
            if (Objects.isNull(module)
                    || !Objects.equals(module.getOrgId(), user.getOrgId())
                    || !Integer.valueOf(1).equals(module.getEnabled())
                    || ObjectUtil.defaultIfNull(module.getDefaultLimit(), 0) <= 0) {
                return null;
            }
            return module;
        }
        if (StrUtil.isNotBlank(requestUri)) {
            RiskModule module = matchModule(requestUri);
            if (Objects.isNull(module)) {
                String aliasPath = aliasedCliPath(requestUri);
                if (!StrUtil.equals(aliasPath, requestUri)) {
                    // GGXM-7458 D-12：CLI 列表路径按别名重试，使其纳入模块计量而不是直接放行
                    module = matchModule(aliasPath);
                    if (Objects.nonNull(module)) {
                        log.debug("CLI 路径按别名命中受控模块，requestUri={}, aliasPath={}, moduleId={}",
                                requestUri, aliasPath, module.getModuleId());
                    }
                }
            }
            return module;
        }
        return null;
    }

    /**
     * 按前缀把 CLI 路径转换为网页模块可识别的路径。
     *
     * @param requestUri CLI 请求路径
     * @return 转换后的路径；无规则命中时返回原路径
     */
    private String aliasedCliPath(String requestUri) {
        if (StrUtil.isBlank(cliPathAliasConfig)) {
            return requestUri;
        }
        for (String rule : StrUtil.split(cliPathAliasConfig, StrUtil.C_COMMA)) {
            int splitIndex = rule.indexOf('=');
            if (splitIndex <= 0 || splitIndex == rule.length() - 1) {
                continue;
            }
            String cliPrefix = StrUtil.removeSuffix(StrUtil.trim(rule.substring(0, splitIndex)), "/");
            String webPrefix = StrUtil.removeSuffix(StrUtil.trim(rule.substring(splitIndex + 1)), "/");
            if (StrUtil.isBlank(cliPrefix) || StrUtil.isBlank(webPrefix)) {
                continue;
            }
            if (StrUtil.equals(requestUri, cliPrefix) || StrUtil.startWith(requestUri, cliPrefix + "/")) {
                return webPrefix + StrUtil.subSuf(requestUri, cliPrefix.length());
            }
        }
        return requestUri;
    }

    /**
     * 查询用户级全站锁定到期时间（CLI 渠道）。
     * <p>沿用现有 Redis 异常降级语义；计数存储整体不可用会在后续计数/列表操作中暴露，
     * 由 CLI 编排统一按 RISK_UNAVAILABLE 处理。</p>
     *
     * @return 锁定到期时间；未锁定返回 null
     */
    public Date getCliUserBlockUntil(SimpleUserInfo user) {
        return queryUserBlockUntil(user);
    }

    /**
     * CLI 模块级准入判定：白名单豁免、模块锁定、管理员临时解锁窗口。
     * <p>CLI 不提供滑块/图片人机验证交互，故不执行验证码挑战。返回非 null 为终态，
     * 返回 null 表示可继续计量。</p>
     *
     * @param user   风控归属用户
     * @param module 受控模块
     * @return 终态结果（白名单/锁定/解锁窗口）；null 表示未命中，可继续计数
     */
    public RiskCheckResultVo checkCliModuleAccess(SimpleUserInfo user, RiskModule module) {
        RiskCheckResultVo result = new RiskCheckResultVo();
        result.setMonitored(Boolean.TRUE);
        result.setModuleId(module.getModuleId());
        result.setModuleName(module.getModuleName());

        if (riskWhitelistService.isWhitelisted(user.getUserId(), module.getModuleId())) {
            result.setWhitelisted(Boolean.TRUE);
            return result;
        }

        Date lockUntil = queryBlockedUntil(user, module, result);
        if (Objects.nonNull(lockUntil)) {
            result.setBlocked(Boolean.TRUE);
            result.setLockUntil(lockUntil);
            result.setMessage(RiskErrorCode.RISK_BLOCKED_TIP.getMessage());
            return result;
        }

        Date unlockUntil = queryUnlockWindow(user, module);
        if (Objects.nonNull(unlockUntil)) {
            result.setUnlocked(Boolean.TRUE);
            result.setUnlockUntil(unlockUntil);
            return result;
        }
        return null;
    }

    /**
     * CLI 详情类访问按业务档案归一键去重计数并执行梯次处置。
     * <p>与网页共用 {@code risk:browse:count} 当日计数与 {@code risk:resource} 去重集合，
     * field 使用 {@code archive:{archiveKey}}；同一档案的详情、全景、联系人、跟进等子资源
     * 应由调用方归并为同一 archiveKey（邮件详情使用 {@code mail:{mailId}}）。
     * 调用前应先通过 {@link #checkCliModuleAccess}。</p>
     *
     * @param user       风控归属用户
     * @param module     受控模块
     * @param archiveKey 业务档案归一键
     * @return 计数与梯次处置结果
     */
    public RiskCheckResultVo countCliArchive(SimpleUserInfo user, RiskModule module, String archiveKey) {
        RiskCheckResultVo result = new RiskCheckResultVo();
        result.setMonitored(Boolean.TRUE);
        result.setModuleId(module.getModuleId());
        result.setModuleName(module.getModuleName());

        String dedupField = CLI_ARCHIVE_FIELD_PREFIX + archiveKey;
        if (!markFirstVisit(user, module, dedupField)) {
            int previous = currentCount(user, module);
            int effective = calcEffectiveLimit(user.getUserId(), module);
            result.setBrowseCount(previous);
            result.setEffectiveLimit(effective);
            result.setRemainCount(Math.max(effective - previous, 0));
            return result;
        }

        int browseCount = increaseCount(user, module, result);
        // GGXM-7458 RISK-03：计数存储（Redis 与降级库）均不可用时不能按 0 放行，抛出由 CLI 编排兜底为 RISK_UNAVAILABLE
        if (browseCount <= 0) {
            throw new IllegalStateException("CLI 风控计数存储不可用，userId=" + user.getUserId()
                    + ", moduleId=" + module.getModuleId());
        }
        int effectiveLimit = calcEffectiveLimit(user.getUserId(), module);
        result.setBrowseCount(browseCount);
        result.setEffectiveLimit(effectiveLimit);
        result.setRemainCount(Math.max(effectiveLimit - browseCount, 0));

        RiskGlobalTier tier = riskGlobalTierService.loadEnabledTier();
        if (Objects.isNull(tier) || CollUtil.isEmpty(tier.getItems())) {
            return result;
        }
        RiskGlobalTierItem hitItem = matchHighestTier(tier, browseCount, effectiveLimit);
        if (Objects.isNull(hitItem)) {
            return result;
        }
        result.setTierName(hitItem.getTierName());
        result.setHandleType(hitItem.getHandleType());
        boolean block = RiskEnums.HandleType.containsBlock(hitItem.getHandleType());
        if (block) {
            Date until = calcLockUntil(hitItem, tier, new Date());
            result.setBlocked(Boolean.TRUE);
            result.setLockUntil(until);
            result.setMessage(RiskErrorCode.RISK_BLOCKED_TIP.getMessage());
            writeBlockStatus(user, module, until);
        }
        // 同一梯次当日只产生一次事件与通知（与网页主链路一致）
        if (markTierFirstHit(user, module, hitItem)) {
            Long eventId = createEvent(user, module, tier, hitItem, browseCount, effectiveLimit, result);
            result.setEventId(eventId);
        }
        return result;
    }

}
