package com.huake.erp.fms.filing.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import java.util.List;

/**
 * 退税备案库资料匹配参数（异步任务，只补无文件行，R-32）。
 *
 * @author jiangzhongcheng
 * @since 2026-11-05
 */
@Getter
@Setter
public class FilingMatchReqVo {

    @ApiModelProperty("勾选报关单号集合，支持多票")
    @NotEmpty(message = "请先勾选报关单")
    private List<String> customsNos;
}
