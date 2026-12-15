package com.huake.erp.co.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 会议列表左侧数量相应接口
 *
 * @author jiangzc
 * @since 2025-02-25
 */
@Getter
@Setter
@ToString
@ApiModel("会议列表左侧数量相应接口")
public class CoConferenceLiftNumRespVo implements Serializable {


    @Serial
    private static final long serialVersionUID = 5744668804585411114L;


    @ApiModelProperty("全部会议")
    private Integer allNum;

    @ApiModelProperty("我主持的")
    private Integer presidedNum;

    @ApiModelProperty("我参与的")
    private Integer participationNum;

    @ApiModelProperty("我创建的")
    private Integer createdNum;

    @ApiModelProperty("未开始的")
    private Integer unCompletedNum;

    @ApiModelProperty("进行中的")
    private Integer executeNum;

    @ApiModelProperty("已结束的")
    private Integer completedNum;

    @ApiModelProperty("已取消的")
    private Integer closedNum;


}
