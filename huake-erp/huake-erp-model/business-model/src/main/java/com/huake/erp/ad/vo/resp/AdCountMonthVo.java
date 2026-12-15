package com.huake.erp.ad.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 月度计数VO（用于新增线索/客户/联系人的按月实时统计）
 *
 * @author 苗朝府
 * @since 2026-08-04
 */
@Getter
@Setter
@ToString
@ApiModel("月度计数统计")
public class AdCountMonthVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("月份（1-12）")
    private Integer statMonth;

    @ApiModelProperty("计数")
    private Integer cnt;
}
