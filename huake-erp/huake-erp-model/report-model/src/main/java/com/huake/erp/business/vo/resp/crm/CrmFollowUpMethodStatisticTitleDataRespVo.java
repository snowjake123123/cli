package com.huake.erp.business.vo.resp.crm;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 标题对应的平均值
 *
 * @author heyangyang
 * @since 2025-04-25
 */

@Getter
@Setter
public class CrmFollowUpMethodStatisticTitleDataRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("类型 1 一级标题 2 二级标题")
    private Integer type;

    @ApiModelProperty("标题内容")
    private String name;

    @ApiModelProperty("跟进值")
    private Long value;

}
