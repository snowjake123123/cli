package com.huake.erp.flashnote.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.dao.FlashNoteConfigMapper;
import com.huake.erp.flashnote.entity.FlashNoteConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * AI 云记存储策略（每个组织一份）：录音保留多久、转写保留多久、录音时怎么转写。
 * 纪要不清理。没保存过时用默认值，读取不落库。
 *
 * @author 苗朝府
 * @since 2026-11-12
 */
@Service
public class FlashNoteConfigService {
    /**
     * 录完整段识别（默认，积分最省）
     */
    public static final String MODE_FILE = "FILE";
    /**
     * 边录边转：录音时分段出字，录完整段再识别一次（积分约两倍）
     */
    public static final String MODE_LIVE = "LIVE";

    private static final int DEFAULT_AUDIO_MONTHS = 6;
    private static final int MAX_AUDIO_MONTHS = 12;
    private static final int DEFAULT_TRANSCRIPT_MONTHS = 12;
    private static final int MAX_TRANSCRIPT_MONTHS = 72;

    @Resource
    private FlashNoteConfigMapper configMapper;

    /**
     * 边录边转每段多少秒：服务端配置，不对用户开放
     */
    @Value("${flash-note.chunk-seconds:15}")
    private int chunkSeconds;

    /**
     * 当前组织的存储策略；没保存过返回默认值（不落库）。
     *
     * @return 配置
     */
    public FlashNoteConfig getOrCreate() {
        FlashNoteConfig config = stored();
        if (config == null) {
            config = new FlashNoteConfig();
            config.setOrgId(SecurityUtil.getCurrentOrgId());
            config.setAudioMonths(DEFAULT_AUDIO_MONTHS);
            config.setTranscriptMonths(DEFAULT_TRANSCRIPT_MONTHS);
            config.setTranscribeMode(MODE_FILE);
        }
        if (config.getAudioMonths() == null) {
            config.setAudioMonths(DEFAULT_AUDIO_MONTHS);
        }
        if (config.getTranscriptMonths() == null) {
            config.setTranscriptMonths(DEFAULT_TRANSCRIPT_MONTHS);
        }
        config.setChunkSeconds(chunkSeconds);
        return config;
    }

    /**
     * 保存存储策略。
     *
     * @param req 录音保留月数、转写保留月数、识别方式
     * @return 保存后的配置
     */
    public FlashNoteConfig save(FlashNoteConfig req) {
        FlashNoteConfig current = getOrCreate();
        current.setAudioMonths(months(req.getAudioMonths(), current.getAudioMonths(), MAX_AUDIO_MONTHS));
        current.setTranscriptMonths(months(req.getTranscriptMonths(), current.getTranscriptMonths(), MAX_TRANSCRIPT_MONTHS));
        if (req.getTranscribeMode() != null) {
            current.setTranscribeMode(MODE_LIVE.equals(req.getTranscribeMode()) ? MODE_LIVE : MODE_FILE);
        }
        if (current.getId() == null) {
            configMapper.insert(current);
        } else {
            configMapper.updateById(current);
        }
        return current;
    }

    /**
     * 当前组织是否开启边录边转
     *
     * @return 开启返回 true
     */
    public boolean isLiveTranscribe() {
        return MODE_LIVE.equals(getOrCreate().getTranscribeMode());
    }

    private FlashNoteConfig stored() {
        LambdaQueryWrapper<FlashNoteConfig> wrapper = new LambdaQueryWrapper<>();
        var user = FlashNotePermissionService.requireOrgUser();
        wrapper.eq(FlashNoteConfig::getTenantId, user.getTenantId()).eq(FlashNoteConfig::getOrgId, user.getOrgId());
        wrapper.orderByDesc(FlashNoteConfig::getCreateTime).last("limit 1");
        return configMapper.selectOne(wrapper);
    }

    /**
     * 月数只接受 1 到上限之间的值，其余保持原值（0 或负数不能当成「永不清理」）。
     */
    private static int months(Integer value, int current, int max) {
        return value == null || value <= 0 ? current : Math.min(value, max);
    }
}
