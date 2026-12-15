package com.huake.erp.hr.vo.resp.review;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 申诉评分记录响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-26
 */
@Getter
@Setter
@ToString
@ApiModel("申诉评分记录响应实体类")
public class PerfReviewScoreRecordVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 5690171313735475032L;

    @ApiModelProperty("复审单id")
    private Long reviewId;

    @ApiModelProperty("评分日期")
    private Date scoreTime;

    @ApiModelProperty("评分人")
    private String scorer;

    @ApiModelProperty("评分结果")
    private String scoreResult;

}
