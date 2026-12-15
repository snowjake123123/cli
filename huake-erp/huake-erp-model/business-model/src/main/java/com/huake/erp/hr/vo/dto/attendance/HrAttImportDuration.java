package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

/**
 * 外部时长的数量、单位和原文，天数只有取得业务换算快照时才转换为分钟。
 *
 * @author lwk
 * @since 2026-10-26
 */
@Getter
@Setter
public class HrAttImportDuration {
    /**
     * 来源数量，缺失为空。
     */
    private BigDecimal value;
    /**
     * 来源单位：1分钟、2小时、3天。
     */
    private Integer unit;
    /**
     * 保留单位的展示文本。
     */
    private String text;
    /**
     * 可以确定的分钟数；天单位无业务换算依据或来源缺失时为空。
     */
    private Integer minutes;
}
