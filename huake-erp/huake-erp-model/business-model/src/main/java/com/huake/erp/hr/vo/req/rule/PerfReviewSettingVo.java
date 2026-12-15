package com.huake.erp.hr.vo.req.rule;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 绩效设置-复审设置
 *
 * @author heyangyang
 * @since 2024-08-08
 */
@Getter
@Setter
@ToString
public class PerfReviewSettingVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 7739095201054772670L;

    @ApiModelProperty("第一次复审")
    private PerfReviewFirstVo firstReview;

    @ApiModelProperty("第二次复审")
    private PerfReviewSecondVo secondReview;

}
