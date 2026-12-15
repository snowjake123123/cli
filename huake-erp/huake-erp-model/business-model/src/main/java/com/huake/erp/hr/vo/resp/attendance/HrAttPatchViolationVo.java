package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 补卡资格校验违规项。
 *
 * @author sunxk
 * @since 2026-10-08
 */
@Getter
@Setter
@ApiModel("补卡资格校验违规项")
public class HrAttPatchViolationVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("违规错误码")
    private Integer code;

    @ApiModelProperty("可直接展示的违规文案")
    private String message;

    public HrAttPatchViolationVo() {
    }

    public HrAttPatchViolationVo(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
