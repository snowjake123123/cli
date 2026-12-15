package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 凭证所属发送版本的导入修订摘要。
 *
 * @author sunxk
 * @since 2026-10-16
 */
@Getter
@Setter
public class HrAttConfirmRevisionSummaryRespVo {
    @ApiModelProperty("本人员本发送版本实际采用的修订明细数量，无修订为0")
    private Integer revisionCount;
    @ApiModelProperty("去重后的修订说明，无修订为空列表")
    private List<String> revisionReasons;
    @ApiModelProperty("本版本采用的全部修订明细，时间值单位为小时")
    private List<HrAttConfirmRevisionRespVo> items;
}
