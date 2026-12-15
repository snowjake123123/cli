package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 日程未完成数据查询
 *
 * @author heyangyang
 * @since 2025-12-18
 */

@Getter
@Setter
public class SysScheduleInfoTargetVo implements Serializable {

    @ApiModelProperty("跳转目标类型")
    private Long targetId;

    @ApiModelProperty("用户集合")
    private List<Long> userIdList;

}
