package com.huake.erp.hr.vo.req.rule;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 特权评分人信息
 *
 * @author heyangyang
 * @since 2024-12-17
 */
@Getter
@Setter
@ToString
public class PerfRulePrivilegeUserVo implements Serializable {

    @ApiModelProperty("评分人ID")
    private Long userId;

    @ApiModelProperty("评分人名称")
    private String userName;
}
