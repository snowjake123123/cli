package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 职级不分页查询请求参数
 *
 * @author lwk
 * @date 2026-06-05
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "HrGradeLevelListReqVo", description = "职级不分页查询请求参数")
public class HrGradeLevelListReqVo extends PageVO {

    @ApiModelProperty(value = "所属职级通道ID")
    private Long channelId;

    @ApiModelProperty(value = "启用状态：0-启用，1-禁用")
    private Integer enable;
}
