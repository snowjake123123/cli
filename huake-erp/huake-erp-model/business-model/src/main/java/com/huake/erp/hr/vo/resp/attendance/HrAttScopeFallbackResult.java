package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 考勤组人员回落结果。
 *
 * <p>回落失败不影响保存或删除主流程：无命中人员不写明细，
 * 由基础设置「未加入考勤组」风险卡实时计数展示。</p>
 *
 * @author lwk
 * @since 2026-10-08
 */
@Getter
@Setter
@ApiModel("考勤组人员回落结果")
public class HrAttScopeFallbackResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("回落成功并已写入明细的人员ID")
    private List<Long> succeededUserIds = Collections.emptyList();

    @ApiModelProperty("人员ID到胜出考勤组ID的映射，供日志与排障")
    private Map<Long, Long> fallbackMap = Collections.emptyMap();

    @ApiModelProperty("无任何声明命中的人员ID，即未归组")
    private List<Long> unassignedUserIds = Collections.emptyList();

    /**
     * 判断本次回落是否未产生任何变更。
     *
     * @return 是否无变更
     */
    public boolean isEmpty() {
        return succeededUserIds.isEmpty() && unassignedUserIds.isEmpty();
    }
}