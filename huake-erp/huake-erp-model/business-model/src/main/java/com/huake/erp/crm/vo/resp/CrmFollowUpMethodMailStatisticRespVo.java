package com.huake.erp.crm.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 邮箱返回数据
 *
 * @author heyangyang
 * @since 2025-04-23
 */
@Getter
@Setter
public class CrmFollowUpMethodMailStatisticRespVo implements Serializable {

    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("数量")
    private Integer count = 0;

}
