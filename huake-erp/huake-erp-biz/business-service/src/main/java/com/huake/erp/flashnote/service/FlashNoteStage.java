package com.huake.erp.flashnote.service;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * AI 云记的处理阶段（fn_note.status）。只表达「录音处理到哪一步」，是否已关联业务看 fn_note_relation。
 *
 * <p>前四个是处理中：每一步由 {@link com.huake.erp.flashnote.service.pipeline.FlashNotePipeline} 认领、执行、推进，
 * 状态都在库里，实例重启后由其他实例接手。</p>
 *
 * @author kian
 * @since 2026-11-20
 */
@Getter
public enum FlashNoteStage {
    /**
     * 原文件（临时目录）等待整理成正式录音：视频抽音轨、转码成 mp3，或原样登记
     */
    EXTRACTING("转写中", true),
    /**
     * 录音已就绪，等待提交转写任务
     */
    SUBMITTING("转写中", true),
    /**
     * 转写任务已提交，等待结果
     */
    TRANSCRIBING("转写中", true),
    /**
     * 转写已入库，等待生成纪要
     */
    TRANSCRIBED("纪要生成中", true),
    /**
     * 纪要已生成
     */
    SUMMARIZED("纪要已生成", false),
    /**
     * 处理失败（原因在 fail_reason），可以重试
     */
    FAILED("处理失败", false);

    /** 识别已完成但没有有效语音，重复提交同一音源无法恢复。 */
    public static final String NO_SPEECH_REASON = "录音里没有识别到说话声，请检查麦克风是否有声音后重新录";

    /**
     * 处理中的阶段
     */
    public static final List<String> PENDING = Arrays.stream(values()).filter(FlashNoteStage::isPending)
            .map(Enum::name).toList();

    /**
     * 显示名称
     */
    private final String label;
    /**
     * 是否还在处理中
     */
    private final boolean pending;

    FlashNoteStage(String label, boolean pending) {
        this.label = label;
        this.pending = pending;
    }

    /**
     * 显示名称；不认识的值原样返回。
     *
     * @param code 阶段
     * @return 名称
     */
    public static String labelOf(String code) {
        return Arrays.stream(values()).filter(s -> s.name().equals(code)).map(FlashNoteStage::getLabel).findFirst()
                .orElse(code == null ? "" : code);
    }
}
