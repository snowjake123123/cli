package com.huake.erp.risk.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.redis.util.RedisUtil;
import com.huake.erp.common.tools.util.QuickSqlUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.risk.model.enums.RiskRedisKeyEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.risk.model.msg.RiskErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.EnableOrDisableReqVo;
import com.huake.erp.risk.dao.RiskCaptchaRuleMapper;
import com.huake.erp.risk.model.entity.RiskCaptchaRule;
import com.huake.erp.risk.model.enums.RiskEnums;
import com.huake.erp.risk.model.vo.req.RiskCaptchaRuleReqVo;
import com.huake.erp.risk.model.vo.req.RiskCaptchaRuleSaveVo;
import com.huake.erp.risk.model.vo.resp.RiskCaptchaRuleRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/**
 * 风控-人机交互验证规则服务
 * <p>每模块一条规则：窗口期 N 秒内触发阈值 M 次即返回 challengeRequired，前端弹 challengeType 对应验证窗</p>
 * <p>verify 通过即清零 Redis 挑战计数，不影响浏览量计数</p>
 *
 * @author workbuddy
 * @since 2026-08-10
 */
@Slf4j
@Service
public class RiskCaptchaRuleService extends ServiceImpl<RiskCaptchaRuleMapper, RiskCaptchaRule> {

    /**
     * 窗口期最小值(秒)
     */
    private static final int MIN_WINDOW = 10;
    /**
     * 窗口期最大值(秒)
     */
    private static final int MAX_WINDOW = 3600;
    /**
     * 触发阈值最小值
     */
    private static final int MIN_THRESHOLD = 1;
    /**
     * 触发阈值最大值
     */
    private static final int MAX_THRESHOLD = 999;

    /**
     * 图片验证码字符长度
     */
    private static final int CAPTCHA_LEN = 4;
    /**
     * 图片验证码有效期(秒)
     */
    private static final int CAPTCHA_TTL = 300;
    /**
     * 验证码图片宽
     */
    private static final int CAPTCHA_WIDTH = 130;
    /**
     * 验证码图片高
     */
    private static final int CAPTCHA_HEIGHT = 46;
    /**
     * 验证码图片背景色
     */
    private static final Color CAPTCHA_BG = new Color(245, 247, 250);

    @Resource
    private RiskAuditLogService riskAuditLogService;

    /**
     * 分页查询验证规则
     */
    public BaseResult<Page<RiskCaptchaRuleRespVo>> pageRule(RiskCaptchaRuleReqVo reqVo) {
        // 组织隔离：验证规则列表仅查询当前登录组织的数据
        reqVo.setOrgId(SecurityUtil.getCurrentOrgId());
        Page<RiskCaptchaRuleRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(baseMapper.selectCaptchaRulePage(page, reqVo));
    }

    /**
     * 保存验证规则
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> saveRule(RiskCaptchaRuleSaveVo saveVo) {
        BaseResult<Integer> check = checkSaveVo(saveVo);
        if (!check.isSuccess()) {
            return check;
        }
        RiskCaptchaRule origin = baseMapper.selectOne(new LambdaQueryWrapper<RiskCaptchaRule>()
                .eq(RiskCaptchaRule::getModuleId, saveVo.getModuleId())
                .orderByDesc(RiskCaptchaRule::getRuleId)
                .last("limit 1"));
        if (Objects.isNull(saveVo.getRuleId())) {
            // 新增
            if (Objects.nonNull(origin)) {
                return BaseResult.ofFail(RiskErrorCode.RISK_CAPTCHA_RULE_EXIST);
            }
            RiskCaptchaRule rule = new RiskCaptchaRule();
            BeanUtil.copyProperties(saveVo, rule, "ruleId");
            rule.setRuleId(IdWorker.getId());
            rule.setOrgId(SecurityUtil.getCurrentOrgId());
            rule.setEnabled(ObjectUtil.defaultIfNull(saveVo.getEnabled(), 1));
            int rows = baseMapper.insert(rule);
            riskAuditLogService.record(RiskEnums.AuditAction.CREATE, RiskEnums.AuditTarget.CAPTCHA,
                    rule.getRuleId(), null, rule);
            return BaseResult.ofSuccess(rows);
        }
        // 修改
        if (Objects.isNull(origin) || !Objects.equals(origin.getRuleId(), saveVo.getRuleId())) {
            return BaseResult.ofFail(RiskErrorCode.RISK_CAPTCHA_RULE_NOT_EXIST);
        }
        RiskCaptchaRule update = new RiskCaptchaRule();
        BeanUtil.copyProperties(saveVo, update);
        int rows = baseMapper.updateById(update);
        riskAuditLogService.record(RiskEnums.AuditAction.UPDATE, RiskEnums.AuditTarget.CAPTCHA,
                update.getRuleId(), origin, update);
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 批量删除验证规则
     * <p>采用物理删除：表唯一索引 uk_tenant_org_module 含 delete_flag，
     * 逻辑删除(0→1)会与历史已删行(delete_flag=1)撞唯一索引导致 500；
     * 配置类表删除无审计依赖，物理删除 + 审计日志留痕即可。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> delete(List<Long> idList) {
        if (CollUtil.isEmpty(idList)) {
            return BaseResult.ofFail(CommonErrorCode.DELETE_IS_EMPTY_INVALID);
        }
        int rows = baseMapper.physicalBatchDelete(idList);
        idList.forEach(id -> riskAuditLogService.record(RiskEnums.AuditAction.DELETE,
                RiskEnums.AuditTarget.CAPTCHA, id, null, null));
        return BaseResult.ofSuccess(rows);
    }

    /**
     * 启用/停用验证规则
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Integer> enableOrDisable(EnableOrDisableReqVo reqVo) {
        BaseResult<Integer> result = QuickSqlUtil.enableOrDisable(reqVo, baseMapper, "enabled");
        if (result.isSuccess() && CollUtil.isNotEmpty(reqVo.getIdList())) {
            reqVo.getIdList().forEach(id -> riskAuditLogService.record(RiskEnums.AuditAction.UPDATE,
                    RiskEnums.AuditTarget.CAPTCHA, id, null, reqVo));
        }
        return result;
    }

    /**
     * 查询模块对应的启用中的验证规则
     * <p>拦截链使用：模块命中后调用，命中即走挑战判定</p>
     */
    public RiskCaptchaRule getEnabledRuleByModule(Long moduleId) {
        if (Objects.isNull(moduleId)) {
            return null;
        }
        return baseMapper.selectOne(new LambdaQueryWrapper<RiskCaptchaRule>()
                .eq(RiskCaptchaRule::getModuleId, moduleId)
                .eq(RiskCaptchaRule::getOrgId, SecurityUtil.getCurrentOrgId())
                .eq(RiskCaptchaRule::getEnabled, 1)
                .last("limit 1"));
    }

    /**
     * 增加模块挑战计数(Redis)；返回累加后的当前次数
     * <p>key 过期时间取窗口期，保证跨窗口自动清理</p>
     */
    public long increaseChallengeCount(Long tenantId, Long orgId, Long userId, RiskCaptchaRule rule) {
        try {
            String key = RiskRedisKeyEnum.RISK_CHALLENGE_COUNT.getRealKey(tenantId, orgId, userId, rule.getModuleId());
            Long count = RedisUtil.strIncrement(key);
            if (ObjectUtil.isNull(count)) {
                return 0L;
            }
            if (count == 1L) {
                long expire = Math.max(rule.getWindowSeconds(), 1L);
                RedisUtil.setExpireByKey(key, expire);
            }
            return count;
        } catch (Exception e) {
            log.warn("增加挑战计数失败，降级放行 userId={} moduleId={}", userId, rule.getModuleId(), e);
            return 0L;
        }
    }

    /**
     * 清零模块挑战计数
     * <p>验证通过或解锁时调用</p>
     */
    public void clearChallengeCount(Long tenantId, Long orgId, Long userId, Long moduleId) {
        try {
            String key = RiskRedisKeyEnum.RISK_CHALLENGE_COUNT.getRealKey(tenantId, orgId, userId, moduleId);
            RedisUtil.delete(key);
        } catch (Exception e) {
            log.warn("清空挑战计数失败 userId={} moduleId={}", userId, moduleId, e);
        }
    }

    /**
     * 预置一次挑战计数抵扣（验证通过时调用）
     * <p>验证通过后前端会重放被拦截的原请求，重放同样走 /risk/check 计数（INCR）。
     * 将计数置为 -1，重放 INCR 后归 0，抵掉重放这次计数，保证「每满 N 次真实访问触发一次」的节奏；
     * 若不抵扣，重放占 1 个名额，用户感知为每 N-1 次点击就再次弹验证窗。</p>
     */
    public void creditChallengeCount(Long tenantId, Long orgId, Long userId, Long moduleId) {
        try {
            RiskCaptchaRule rule = getEnabledRuleByModule(moduleId);
            if (Objects.isNull(rule)) {
                return;
            }
            String key = RiskRedisKeyEnum.RISK_CHALLENGE_COUNT.getRealKey(tenantId, orgId, userId, moduleId);
            long expire = Math.max(rule.getWindowSeconds(), 1L);
            RedisUtil.strSet(key, -1L, expire);
        } catch (Exception e) {
            log.warn("预置挑战计数抵扣失败 userId={} moduleId={}", userId, moduleId, e);
        }
    }

    /**
     * 生成图片验证码：随机 4 位码，绘制成图片(base64)返回，并将验证码写入 Redis(键按 用户:模块 隔离，5 分钟有效)
     *
     * @param moduleId 受控模块ID
     * @return 包含 base64 图片(image)与有效期秒数(expireSeconds)的地图；获取不到用户或模块ID时返回空图
     */
    public Map<String, Object> generateImage(Long moduleId) {
        Map<String, Object> result = new HashMap<>(2);
        // 切换账号场景风控归属原始账号，验证码也按原始账号生成，保证挑战计数/验证码/验证通过三者归属一致
        SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
        if (Objects.isNull(user) || Objects.isNull(moduleId)) {
            return result;
        }
        String code = randomCode(CAPTCHA_LEN);
        try {
            String key = captchaCodeKey(user, moduleId);
            RedisUtil.strSet(key, code, CAPTCHA_TTL);
        } catch (Exception e) {
            log.warn("写入图片验证码 Redis 失败 moduleId={} userId={}", moduleId, user.getUserId(), e);
        }
        result.put("image", "data:image/png;base64," + drawCaptcha(code));
        result.put("expireSeconds", CAPTCHA_TTL);
        return result;
    }

    /**
     * 校验图片验证码答案（忽略大小写），校验通过即删除该验证码
     *
     * @param moduleId 受控模块ID
     * @param answer   用户输入答案
     * @return true-校验通过
     */
    public boolean verifyImageCode(Long moduleId, String answer) {
        // 切换账号场景风控归属原始账号，校验也用原始账号的验证码
        SimpleUserInfo user = SecurityUtil.getOriginSimpleUser();
        if (Objects.isNull(user) || Objects.isNull(moduleId) || StrUtil.isBlank(answer)) {
            return false;
        }
        try {
            String key = captchaCodeKey(user, moduleId);
            Object stored = RedisUtil.strGet(key);
            if (Objects.isNull(stored)) {
                return false;
            }
            boolean ok = StrUtil.equalsIgnoreCase(String.valueOf(stored), answer.trim());
            if (ok) {
                RedisUtil.delete(key);
            }
            return ok;
        } catch (Exception e) {
            log.warn("校验图片验证码失败 moduleId={} userId={}", moduleId, user.getUserId(), e);
            return false;
        }
    }

    /**
     * 图片验证码 Redis 键：{租户}:{组织}:risk:captcha:code:{用户}:{模块}，与系统 Redis 前缀约定保持一致
     */
    private String captchaCodeKey(SimpleUserInfo user, Long moduleId) {
        return user.getTenantId() + ":" + user.getOrgId() + ":risk:captcha:code:"
                + user.getUserId() + ":" + moduleId;
    }

    /**
     * 生成验证码字符串（排除易混淆的 0/O/1/I）
     */
    private static String randomCode(int len) {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        Random random = new Random();
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    /**
     * 用纯 AWT 绘制验证码图片并转为 base64
     */
    private static String drawCaptcha(String code) {
        try {
            BufferedImage image = new BufferedImage(CAPTCHA_WIDTH, CAPTCHA_HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(CAPTCHA_BG);
            g.fillRect(0, 0, CAPTCHA_WIDTH, CAPTCHA_HEIGHT);

            Random random = new Random();
            // 干扰线
            g.setStroke(new BasicStroke(1.2f));
            for (int i = 0; i < 6; i++) {
                g.setColor(randColor(random));
                g.drawLine(random.nextInt(CAPTCHA_WIDTH), random.nextInt(CAPTCHA_HEIGHT),
                        random.nextInt(CAPTCHA_WIDTH), random.nextInt(CAPTCHA_HEIGHT));
            }
            // 验证码字符（逐个旋转）
            g.setFont(new Font("SansSerif", Font.BOLD, 26));
            int x = 14;
            for (int i = 0; i < code.length(); i++) {
                g.setColor(randColor(random));
                double angle = (random.nextBoolean() ? 1 : -1) * (random.nextInt(14) + 4) * Math.PI / 180;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.rotate(angle, x, CAPTCHA_HEIGHT / 2.0D);
                g2.drawString(String.valueOf(code.charAt(i)), x, 32);
                g2.dispose();
                x += 28;
            }
            g.dispose();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            return Base64.getEncoder().encodeToString(baos.toByteArray());
        } catch (Exception e) {
            throw new IllegalStateException("生成验证码图片失败", e);
        }
    }

    private static Color randColor(Random random) {
        return new Color(random.nextInt(130) + 30, random.nextInt(130) + 30, random.nextInt(130) + 30);
    }

    /**
     * 保存参数校验
     */
    private BaseResult<Integer> checkSaveVo(RiskCaptchaRuleSaveVo saveVo) {
        if (Objects.isNull(saveVo.getModuleId()) || saveVo.getModuleId() <= 0) {
            return BaseResult.ofFail(RiskErrorCode.RISK_CAPTCHA_MODULE_INVALID);
        }
        if (Objects.isNull(saveVo.getWindowSeconds()) || saveVo.getWindowSeconds() < MIN_WINDOW || saveVo.getWindowSeconds() > MAX_WINDOW) {
            return BaseResult.ofFail(RiskErrorCode.RISK_CAPTCHA_WINDOW_INVALID);
        }
        if (Objects.isNull(saveVo.getThresholdCount()) || saveVo.getThresholdCount() < MIN_THRESHOLD || saveVo.getThresholdCount() > MAX_THRESHOLD) {
            return BaseResult.ofFail(RiskErrorCode.RISK_CAPTCHA_THRESHOLD_INVALID);
        }
        if (Objects.isNull(RiskEnums.ChallengeType.of(saveVo.getChallengeType()))) {
            return BaseResult.ofFail(RiskErrorCode.RISK_CAPTCHA_THRESHOLD_INVALID);
        }
        return BaseResult.ofSuccess();
    }

}