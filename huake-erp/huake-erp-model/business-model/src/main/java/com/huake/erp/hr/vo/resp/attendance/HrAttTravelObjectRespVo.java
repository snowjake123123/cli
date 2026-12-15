package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 出差关联对象响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("出差关联对象响应")
public class HrAttTravelObjectRespVo {

    @ApiModelProperty("对象类型")
    private Integer objectType;
    @ApiModelProperty("对象ID")
    private Long objectId;
    @ApiModelProperty("对象名称快照")
    private String objectName;
    @ApiModelProperty("对象所属组织名称快照")
    private String objectOrgName;
}
