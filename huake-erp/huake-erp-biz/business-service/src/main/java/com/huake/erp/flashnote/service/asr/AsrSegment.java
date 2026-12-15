package com.huake.erp.flashnote.service.asr;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 转写出来的一句话。
 *
 * @author kian
 * @since 2026-11-12
 */
@Data
@AllArgsConstructor
public class AsrSegment {
    /**
     * 说话人（「发言人N」）；模型没有区分说话人时为空
     */
    private String speakerKey;
    /**
     * 起止时间（毫秒）
     */
    private Integer startMs;
    private Integer endMs;
    /**
     * 文字
     */
    private String content;
}
