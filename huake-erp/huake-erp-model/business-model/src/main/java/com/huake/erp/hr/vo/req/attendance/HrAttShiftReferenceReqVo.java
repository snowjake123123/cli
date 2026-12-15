package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import java.util.List;

/**
 * 班次批量引用预检请求。
 *
 * @author lwk
 * @since 2026-10-23
 */
@Getter
@Setter
@ApiModel("班次批量引用预检请求")
public class HrAttShiftReferenceReqVo {

    /**
     * 待预检的稳定班次主档ID集合，不能为空；重复ID按一个班次处理。
     */
    @NotEmpty(message = "{90003}")
    @ApiModelProperty(value = "班次ID集合，不能为空，重复ID去重", required = true)
    private List<@NotNull(message = "{90003}") @Positive(message = "{90003}") Long> ids;
}
