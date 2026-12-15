package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 客户待跟进处理
 *
 * @author heyangyang
 * @since 2025-12-17
 */

@Getter
@Setter
public class CrmScheduleHandlerVo implements Serializable {

    @ApiModelProperty(value = "客户id")
    private Long customerId;

    @ApiModelProperty(value = "参与人id集合")
    private List<Long> userIdList;

    @ApiModelProperty(value = "待跟进类型")
    private Integer followedUpType;

}
