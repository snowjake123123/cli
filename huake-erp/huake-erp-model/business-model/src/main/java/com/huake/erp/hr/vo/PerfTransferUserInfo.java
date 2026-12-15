package com.huake.erp.hr.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 转交人信息
 *
 * @author heyangyang
 * @since 2025-03-08
 */
@Getter
@Setter
@ToString
@ApiModel(value = "PerfTransferUserInfo", description = "评估转交人信息")
public class PerfTransferUserInfo {

    /**
     * 等级
     */
    @ApiModelProperty(value = "转交等级")
    private Integer leave;

    /**
     * 被转交人
     */
    @ApiModelProperty(value = "被转交人")
    private Long userId;

    /**
     * 被转交人名字
     */
    @ApiModelProperty(value = "被转交人名字")
    private String userName;
}
