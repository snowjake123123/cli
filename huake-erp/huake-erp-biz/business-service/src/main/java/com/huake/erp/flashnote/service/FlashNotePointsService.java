package com.huake.erp.flashnote.service;

import cn.hutool.cache.CacheUtil;
import cn.hutool.cache.impl.TimedCache;
import com.huake.erp.common.ai.JhAiException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.service.jhai.JhAiFlashNoteEngine;
import com.huake.erp.flashnote.vo.resp.FlashNotePointsResp;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * AI 云记的积分：录音页的企业余额、预计消耗和「够不够录完后整理」，边录边转每段要给录完后整理留的积分，详情页这条云记已消耗的积分。
 * 积分的账在 jh-ai，这里只查不记。
 *
 * <p>积分不多时先保住录完后的整理（整段转写 + 纪要）：边录边转让路，录音本身不停也不透支。</p>
 *
 * @author ai
 * @since 2026-11-20
 */
@Slf4j
@Service
public class FlashNotePointsService {

    /**
     * 预估纪要积分时按普通语速估逐字稿字数：每秒约 4 个汉字
     */
    private static final int CHARS_PER_SECOND = 4;
    private static final int SECONDS_PER_MINUTE = 60;
    /**
     * 整理费用按整分钟缓存 2 分钟：边录边转每段都要算，预估只取决于全局场景与价目（与企业无关），不必每段都调 jh-ai
     */
    private static final long COST_CACHE_MS = 2 * 60 * 1000L;
    /**
     * 预估时长上限 24 小时：时长来自客户端，限住它才不会溢出，缓存最多 1440 个整分钟
     */
    private static final int MAX_ESTIMATE_SECONDS = 24 * 60 * 60;

    private final TimedCache<Integer, Long> finalCostByMinutes = CacheUtil.newTimedCache(COST_CACHE_MS);

    @Resource
    private JhAiFlashNoteEngine engine;
    @Resource
    private FlashNoteConfigService configService;
    @Resource
    private FlashNoteAuditService auditService;

    /**
     * 录音页：企业余额，以及录这么长预计消耗多少（录完后整理，边录边转时再加实时转写）、余额够不够录完后整理。
     * AI 平台暂时连不上时返回空对象，页面不显示积分、也不拦录音。
     *
     * @param durationSec 已录时长（秒），为空时只返回余额
     * @return 余额与预计消耗，查不到时字段为空
     */
    public FlashNotePointsResp overview(Integer durationSec) {
        return points(durationSec, true);
    }

    /**
     * 开始录音前：企业余额，以及够不够录完后整理 1 分钟的录音（finalShort）。不算边录边转：积分不够时它会自动让路。
     *
     * @return 余额与是否不够，查不到时字段为空（不拦录音）
     */
    public FlashNotePointsResp beforeStart() {
        return points(0, false);
    }

    /**
     * 录完后整理这么长的录音预计花多少积分：整段转写 + 纪要（纪要按 {@link FlashNoteSummaryService#PART_CHARS} 分段时按段数估，
     * 合并那一次不计）。时长按整分钟向上取，和录音页的预计消耗同一口径。
     *
     * @param user        当前用户
     * @param durationSec 录音时长（秒）
     * @return 预计积分
     * @throws JhAiException AI 平台不可用
     */
    public long finalCost(SimpleUserInfo user, int durationSec) {
        int seconds = wholeMinutes(durationSec);
        Long cached = finalCostByMinutes.get(seconds / SECONDS_PER_MINUTE, false);
        if (cached != null) {
            return cached;
        }
        int chars = seconds * CHARS_PER_SECOND;
        int parts = (chars + FlashNoteSummaryService.PART_CHARS - 1) / FlashNoteSummaryService.PART_CHARS;
        long cost = engine.estimateFile(user, seconds)
                + engine.estimateSummary(user, Math.min(chars, FlashNoteSummaryService.PART_CHARS)) * parts;
        finalCostByMinutes.put(seconds / SECONDS_PER_MINUTE, cost);
        return cost;
    }

    /**
     * 余额与整理费用；需要时再加边录边转的预计消耗（单独容错：查不到只是不显示预计，不影响余额与够不够的判断）。
     *
     * @param durationSec  已录时长（秒），为空时只返回余额
     * @param withEstimate 是否算录音页显示的预计消耗
     * @return 积分
     */
    private FlashNotePointsResp points(Integer durationSec, boolean withEstimate) {
        FlashNotePermissionService.requireOrgUser();
        FlashNotePointsResp resp = new FlashNotePointsResp();
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        long finalCost;
        try {
            resp.setBalance(Math.toIntExact(engine.balance(user)));
            if (durationSec == null || durationSec < 0) {
                return resp;
            }
            finalCost = finalCost(user, durationSec);
            resp.setFinalShort(resp.getBalance() < finalCost);
        } catch (JhAiException e) {
            log.warn("查询 AI 云记积分失败：{}", e.getMessage());
            return new FlashNotePointsResp();
        }
        if (withEstimate) {
            try {
                long live = configService.isLiveTranscribe() ? engine.estimateLive(user, wholeMinutes(durationSec)) : 0;
                resp.setEstimate(Math.toIntExact(finalCost + live));
            } catch (JhAiException e) {
                log.warn("预估边录边转积分失败：{}", e.getMessage());
            }
        }
        return resp;
    }

    /**
     * 按整分钟向上取的秒数，至少 1 分钟（刚开始录时也有一个有意义的预估），最多 {@link #MAX_ESTIMATE_SECONDS}。
     *
     * @param durationSec 已录时长（秒）
     * @return 秒数
     */
    private static int wholeMinutes(int durationSec) {
        int seconds = Math.min(Math.max(durationSec, 0), MAX_ESTIMATE_SECONDS);
        return Math.max(1, (seconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE) * SECONDS_PER_MINUTE;
    }

    /**
     * 这条云记已消耗的积分（整段转写、边录边转、纪要、重新生成、智能顾问）。只用于展示：AI 平台暂时连不上时返回空，详情照常打开。
     *
     * @param note 云记
     * @return 已消耗积分，查不到时为空
     */
    public Integer used(FlashNote note) {
        FlashNotePermissionService.requireNoteOrg(note);
        try {
            long total = engine.pointsUsed(note);
            String liveSession = auditService.findLiveSession(note.getNoteId());
            if (liveSession != null) {
                total += engine.livePointsUsed(note, liveSession);
            }
            return Math.toIntExact(total);
        } catch (JhAiException e) {
            log.warn("查询 AI 云记已消耗积分失败 noteId={}：{}", note.getNoteId(), e.getMessage());
            return null;
        }
    }
}
