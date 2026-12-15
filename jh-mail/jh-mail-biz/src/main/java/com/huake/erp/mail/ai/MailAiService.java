package com.huake.erp.mail.ai;

import cn.hutool.cache.CacheUtil;
import cn.hutool.cache.impl.TimedCache;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.mail.ai.client.JhAiCaller;
import com.huake.erp.mail.ai.client.JhAiClient;
import com.huake.erp.mail.ai.client.JhAiException;
import com.huake.erp.mail.ai.client.JhAiProperties;
import com.huake.erp.mail.ai.suggest.MailAiContext;
import com.huake.erp.mail.ai.suggest.MailAiContextClient;
import com.huake.erp.mail.ai.suggest.MailAiSuggestService;
import com.huake.erp.mail.ai.vo.MailAiEstimateReqVo;
import com.huake.erp.mail.ai.vo.MailAiEstimateRespVo;
import com.huake.erp.mail.ai.vo.MailAiPreferenceVo;
import com.huake.erp.mail.ai.vo.MailAiStreamReqVo;
import com.huake.erp.mail.dao.MailAiUserPrefMapper;
import com.huake.erp.mail.entity.MailAiUserPref;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.PreDestroy;
import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

/**
 * 写信页邮件 AI（REQ-0007）的业务编排：权限、取数、拼变量都在这里，模型调用经 Nacos 交给 jh-ai（platform-v1 P5）。
 * <p>
 * 对前端保持 jh-ai 旧接口 /ai/mail/** 的入参与返回，前端只把路径改成 /mail/ai/**。
 *
 * @author ai
 * @since 2026-11-15
 */
@Slf4j
@Service
public class MailAiService {

    private static final String ALL_PERMISSION = "*:*:*";
    /**
     * 使用邮件 AI 的按钮权限
     */
    private static final String MAIL_AI_PERMISSION = "mail:write:ai";
    private static final Set<Integer> REF_COUNTS = Set.of(10, 30, 50, 100);
    private static final int DEFAULT_REF_COUNT = 30;
    private static final String DEFAULT_TARGET_LANG = MailAiLanguage.EN.getCode();
    private static final int TYPICAL_TEXT_CHARS = 600;
    /**
     * 一封邮件给模型的输入硬上限（字符）。场景（模型）的上限更小时以场景为准；模型上下文再大，邮件也不该超过这个量
     */
    private static final int MAX_MAIL_INPUT_CHARS = 200_000;
    private static final long SCENE_CACHE_MILLIS = 30_000L;
    /**
     * 前端生成的请求 ID 会拼进 jh-ai 的路径和请求头，只接受这种格式
     */
    private static final Pattern REQUEST_ID = Pattern.compile("[A-Za-z0-9_-]{8,64}");

    private final TimedCache<String, JSONObject> sceneCache = CacheUtil.newTimedCache(SCENE_CACHE_MILLIS);
    /**
     * 前端断开后通知 jh-ai 停止生成（阻塞 HTTP）：专用小线程池，积压时丢弃——关连接 jh-ai 自己也能感知
     */
    private final ExecutorService cancelExecutor = new ThreadPoolExecutor(1, 2, 60, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(200), r -> {
                Thread t = new Thread(r, "mail-ai-cancel");
                t.setDaemon(true);
                return t;
            }, new ThreadPoolExecutor.DiscardPolicy());

    @Resource
    private JhAiClient jhAiClient;
    @Resource
    private JhAiProperties jhAiProperties;
    @Resource
    private MailAiUserPrefMapper userPrefMapper;
    @Resource
    private MailAiSuggestService suggestService;

    /**
     * 当前用户的面板偏好，没有保存过时返回默认值（显示面板、英语、30 封）
     *
     * @return 偏好
     */
    public MailAiPreferenceVo getPreference() {
        MailAiUserPref pref = findPref(SecurityUtil.getSimpleUser());
        MailAiPreferenceVo vo = pref == null ? null : JSON.parseObject(pref.getPrefs(), MailAiPreferenceVo.class);
        return normalize(vo);
    }

    /**
     * 保存当前用户的面板偏好；不合法的值回到默认
     *
     * @param reqVo 偏好
     */
    public void savePreference(MailAiPreferenceVo reqVo) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        MailAiUserPref pref = findPref(user);
        // 只改传了的项：面板开关和面板里的设置分开保存，互不覆盖
        MailAiPreferenceVo merged = pref == null ? new MailAiPreferenceVo() : JSON.parseObject(pref.getPrefs(), MailAiPreferenceVo.class);
        if (reqVo.getVisible() != null) {
            merged.setVisible(reqVo.getVisible());
        }
        if (reqVo.getTargetLang() != null) {
            merged.setTargetLang(reqVo.getTargetLang());
        }
        if (reqVo.getRefCount() != null) {
            merged.setRefCount(reqVo.getRefCount());
        }
        String json = JSON.toJSONString(normalize(merged));
        Date now = new Date();
        if (pref == null) {
            pref = new MailAiUserPref();
            pref.setTenantId(user.getTenantId());
            pref.setUserId(user.getUserId());
            pref.setPrefs(json);
            pref.setCreateTime(now);
            pref.setUpdateTime(now);
            userPrefMapper.insert(pref);
            return;
        }
        MailAiUserPref update = new MailAiUserPref();
        update.setId(pref.getId());
        update.setPrefs(json);
        update.setUpdateTime(now);
        userPrefMapper.updateById(update);
    }

    /**
     * 当前用户可用的能力：有邮件 AI 按钮权限，且 jh-ai 里对应场景已启用
     *
     * @return 能力编码：polish、translate、suggest
     */
    public List<String> enabledAbilities() {
        if (!hasMailAiPermission()) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        Arrays.stream(MailAiAbility.values())
                .filter(a -> scene(a).getBooleanValue("enabled"))
                .forEach(a -> result.add(a.getCode()));
        return result;
    }

    /**
     * 企业剩余积分与本次预计消耗
     *
     * @param reqVo 能力、参考封数、正文长度
     * @return 剩余与预计
     */
    public MailAiEstimateRespVo estimate(MailAiEstimateReqVo reqVo) {
        MailAiAbility ability = requireAbility(reqVo.getAbility());
        requirePermission();
        int maxInputChars = maxInputChars(ability);
        if (ability == MailAiAbility.SUGGEST) {
            // 往来不足所选封数时按实际封数估；字符数与真正生成时同一口径（MailAiSuggestService）
            int mails = refCount(reqVo.getRefCount());
            if (reqVo.getMailCount() != null) {
                mails = Math.min(mails, reqVo.getMailCount());
            }
            int[] chars = MailAiSuggestService.estimateHistoryChars(mails, maxInputChars);
            JSONObject min = estimateOnce(ability, suggestVariables(chars[0]));
            JSONObject max = chars[1] == chars[0] ? min : estimateOnce(ability, suggestVariables(chars[1]));
            return new MailAiEstimateRespVo(min.getLong("balance"), min.getLong("estimatePoints"),
                    max.getLong("estimatePoints"));
        }
        int chars = reqVo.getTextLength() == null || reqVo.getTextLength() == 0
                ? TYPICAL_TEXT_CHARS : reqVo.getTextLength();
        if (chars > maxInputChars) {
            throw contentTooLong();
        }
        JSONObject variables = JSONObject.of("content", StringUtils.repeat('x', chars));
        if (ability == MailAiAbility.TRANSLATE) {
            variables.put("targetLanguage", MailAiLanguage.EN.getCode());
            variables.put("targetLanguageName", MailAiLanguage.EN.getDisplayName());
        }
        JSONObject est = estimateOnce(ability, variables);
        return new MailAiEstimateRespVo(est.getLong("balance"), est.getLong("estimatePoints"),
                est.getLong("estimatePoints"));
    }

    /**
     * 润色、翻译、智能建议：经 jh-ai 流式生成，异步转发给前端（不占 Tomcat 线程）
     *
     * @param abilityCode 能力编码
     * @param reqVo       请求 ID、正文、目标语言
     * @return SSE
     */
    public SseEmitter stream(String abilityCode, MailAiStreamReqVo reqVo) {
        SseEmitter emitter = new SseEmitter(jhAiProperties.getStreamTimeoutSeconds() * 1000L);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // jh-ai 扣费接口要求幂等键：前端没传时生成一个（这时前端无法按它停止生成，只影响停止按钮）
        String requestId = StringUtils.defaultIfBlank(reqVo.getRequestId(), "mail-" + UUID.randomUUID().toString().replace("-", ""));
        AtomicReference<Runnable> upstream = new AtomicReference<>();
        MailAiSseRelay relay = new MailAiSseRelay(emitter, requestId, () -> stopUpstream(upstream, requestId, user));
        emitter.onTimeout(relay::clientGone);
        emitter.onError(e -> relay.clientGone());
        emitter.onCompletion(relay::clientGone);
        try {
            requireRequestId(requestId);
            JSONObject body = buildStreamBody(abilityCode, reqVo, relay);
            upstream.set(jhAiClient.stream(requireAbility(abilityCode).getSceneKey(), caller(user, requestId), body, relay));
        } catch (JhAiException e) {
            relay.sendError(e.getErrorName(), e.getMessage());
        } catch (RuntimeException e) {
            // 接口声明的是事件流：取往来邮件等步骤的其他异常也要变成 error 事件，否则前端只能看到 HTTP 5xx
            log.warn("邮件 AI 生成失败 requestId={}", requestId, e);
            relay.sendError("AI_UNAVAILABLE", null);
        }
        return emitter;
    }

    /**
     * 智能建议的依据：第一个收件人命中的、当前用户可查看邮件跟进的档案；都没有时为本人邮箱往来
     *
     * @param address 第一个收件人
     * @return { mode, options, mailCount }
     */
    public JSONObject suggestBasis(String address) {
        requirePermission();
        MailAiContext ctx = suggestService.basis(address);
        return JSONObject.of("mode", ctx.getMode(), "options", ctx.getOptions(), "mailCount", ctx.getMailCount());
    }

    /**
     * 停止生成
     *
     * @param requestId 请求 ID
     * @return 是否停止了进行中的生成
     */
    public boolean cancel(String requestId) {
        requireRequestId(requestId);
        return cancel(requestId, SecurityUtil.getSimpleUser());
    }

    private JSONObject buildStreamBody(String abilityCode, MailAiStreamReqVo reqVo, MailAiSseRelay relay) {
        MailAiAbility ability = requireAbility(abilityCode);
        requirePermission();
        String text = reqVo.getText() == null ? "" : reqVo.getText().strip();
        int maxInputChars = maxInputChars(ability);
        // 先在本服务挡住超长正文：不必把它发给 jh-ai 才知道超了
        if (text.length() > maxInputChars) {
            throw contentTooLong();
        }
        JSONObject variables;
        if (ability == MailAiAbility.SUGGEST) {
            if (StringUtils.isBlank(reqVo.getAddress())) {
                throw new JhAiException(53001, "AI_REQUEST_PARAM_INVALID", "先填写收件人");
            }
            MailAiStreamReqVo.Basis basis = reqVo.getBasis();
            MailAiSuggestService.Prepared prepared = suggestService.prepare(new MailAiContextClient.Query(reqVo.getAddress(),
                    basis == null ? null : basis.getType(), basis == null ? null : basis.getId(),
                    refCount(reqVo.getRefCount()), reqVo.getReplyMailId()), text, maxInputChars);
            variables = prepared.variables();
            relay.setDoneExtra(prepared.meta());
        } else {
            if (text.isEmpty()) {
                throw new JhAiException(53006, "AI_CONTENT_EMPTY", "请先填写邮件正文");
            }
            variables = JSONObject.of("content", text);
        }
        if (ability == MailAiAbility.TRANSLATE) {
            MailAiLanguage language = MailAiLanguage.of(reqVo.getTargetLang());
            if (language == null) {
                throw new JhAiException(53001, "AI_REQUEST_PARAM_INVALID", "不支持的目标语言");
            }
            // jh-ai 种子 mail.translate 两个变量都必填：编码 + 中文名（提示词里用名称）
            variables.put("targetLanguage", language.getCode());
            variables.put("targetLanguageName", language.getDisplayName());
        }
        return JSONObject.of("variables", variables);
    }

    private static int refCount(Integer value) {
        return value != null && REF_COUNTS.contains(value) ? value : DEFAULT_REF_COUNT;
    }

    /**
     * 该能力一次输入的字符上限：jh-ai 场景（模型）的上限，再用邮件的硬上限封顶；取不到场景时用硬上限，由 jh-ai 最终判断
     */
    private int maxInputChars(MailAiAbility ability) {
        int max = scene(ability).getIntValue("maxInputChars");
        return max > 0 ? Math.min(max, MAX_MAIL_INPUT_CHARS) : MAX_MAIL_INPUT_CHARS;
    }

    private static JhAiException contentTooLong() {
        return new JhAiException(53005, "AI_CONTENT_TOO_LONG", "内容过长，请删减后再试");
    }

    private static void requireRequestId(String requestId) {
        if (requestId == null || !REQUEST_ID.matcher(requestId).matches()) {
            throw new JhAiException(53001, "AI_REQUEST_PARAM_INVALID", "请求参数不正确");
        }
    }

    /**
     * jh-ai 里该能力场景的状态与输入上限；写信页每次打开都会问，缓存 30 秒（AI 平台改了场景最多 30 秒生效）。
     * 没配 Key 或 jh-ai 不可用时按未启用处理
     */
    private JSONObject scene(MailAiAbility ability) {
        JSONObject cached = sceneCache.get(ability.getSceneKey(), false);
        if (cached == null) {
            try {
                cached = jhAiClient.scene(ability.getSceneKey());
            } catch (JhAiException e) {
                cached = new JSONObject();
            }
            sceneCache.put(ability.getSceneKey(), cached);
        }
        return cached;
    }

    private void stopUpstream(AtomicReference<Runnable> upstream, String requestId, SimpleUserInfo user) {
        Runnable stop = upstream.get();
        if (stop == null) {
            return;
        }
        stop.run();
        // 关闭连接 jh-ai 也能感知；再显式取消一次，确保上游模型流立即停止并按实际用量结算
        cancelExecutor.execute(() -> {
            try {
                cancel(requestId, user);
            } catch (RuntimeException e) {
                log.info("通知 jh-ai 停止生成失败 requestId={} msg={}", requestId, e.getMessage());
            }
        });
    }

    /**
     * 停机时不再通知停止生成（连接断开 jh-ai 自己会停）
     */
    @PreDestroy
    public void shutdown() {
        cancelExecutor.shutdownNow();
    }

    private JSONObject estimateOnce(MailAiAbility ability, JSONObject variables) {
        return jhAiClient.estimate(ability.getSceneKey(), caller(SecurityUtil.getSimpleUser(), null),
                JSONObject.of("variables", variables));
    }

    private static JSONObject suggestVariables(int historyChars) {
        // 没有往来时也给一个字符：全空的输入 jh-ai 会按「内容为空」拒绝估算
        return JSONObject.of("history", StringUtils.repeat('x', Math.max(1, historyChars)), "incoming", "",
                "profile", "", "draft", "");
    }

    private static JhAiCaller caller(SimpleUserInfo user, String requestId) {
        return new JhAiCaller(user.getTenantId(), user.getOrgId(), user.getUserId(), user.getRealName(), requestId);
    }

    /**
     * 同一接入方的任一场景 Key 都能停本接入方的调用：取第一个配置了 Key 的能力
     */
    private boolean cancel(String requestId, SimpleUserInfo user) {
        MailAiAbility any = Arrays.stream(MailAiAbility.values())
                .filter(a -> jhAiClient.configured(a.getSceneKey())).findFirst().orElse(MailAiAbility.POLISH);
        return jhAiClient.cancel(any.getSceneKey(), caller(user, null), requestId);
    }

    private static MailAiAbility requireAbility(String code) {
        MailAiAbility ability = MailAiAbility.of(code);
        if (ability == null) {
            throw new JhAiException(53001, "AI_REQUEST_PARAM_INVALID", "请求参数不正确");
        }
        return ability;
    }

    private void requirePermission() {
        if (!hasMailAiPermission()) {
            throw new JhAiException(53002, "AI_NO_PERMISSION", "没有使用 AI 写信的权限，请联系管理员");
        }
    }

    private boolean hasMailAiPermission() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        for (GrantedAuthority authority : auth.getAuthorities()) {
            String value = authority.getAuthority();
            if (ALL_PERMISSION.equals(value) || MAIL_AI_PERMISSION.equals(value)) {
                return true;
            }
        }
        return false;
    }

    private MailAiUserPref findPref(SimpleUserInfo user) {
        return userPrefMapper.selectOne(new LambdaQueryWrapper<MailAiUserPref>()
                .eq(MailAiUserPref::getTenantId, user.getTenantId())
                .eq(MailAiUserPref::getUserId, user.getUserId())
                .last("LIMIT 1"));
    }

    private static MailAiPreferenceVo normalize(MailAiPreferenceVo vo) {
        MailAiPreferenceVo result = new MailAiPreferenceVo();
        result.setVisible(vo == null || vo.getVisible() == null || vo.getVisible());
        String lang = vo == null ? null : vo.getTargetLang();
        result.setTargetLang(MailAiLanguage.of(lang) != null ? lang : DEFAULT_TARGET_LANG);
        result.setRefCount(refCount(vo == null ? null : vo.getRefCount()));
        return result;
    }
}
