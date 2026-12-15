package com.huake.erp.hr.vo.req.rule;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 第二次复审
 *
 * @author heyangyang
 * @since 2024-12-17
 */
@Getter
@Setter
@ToString
public class PerfReviewSecondVo implements Serializable {

    @ApiModelProperty("复审人id")
    private Long reviewUserId;

    @ApiModelProperty("复审人姓名")
    private String reviewUserName;

    @ApiModelProperty("申诉期限")
    private Integer appealPeriod;

}
