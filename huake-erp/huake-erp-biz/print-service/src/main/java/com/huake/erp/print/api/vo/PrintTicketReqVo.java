package com.huake.erp.print.api.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import javax.validation.constraints.NotBlank;

/**
 * 进入 ql-print 页面换票据
 *
 * @author kian
 * @since 2026-11-02
 */
@Data
public class PrintTicketReqVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("要去的 ql-print 页面（只能是 /print/ 开头的相对地址）")
    @NotBlank
    private String next;
}
