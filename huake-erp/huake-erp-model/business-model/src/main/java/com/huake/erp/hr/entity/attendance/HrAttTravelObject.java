package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 出差关联业务对象。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@TableName(value = "hr_att_travel_object", excludeProperty = {"deleteFlag", "createBy", "updateBy", "updateTime"})
@ApiModel("出差关联业务对象")
public class HrAttTravelObject extends HrAttApplyBaseModel {

    @ApiModelProperty("申请ID")
    private Long applyId;
    @ApiModelProperty("对象类型")
    private Integer objectType;
    @ApiModelProperty("对象ID")
    private Long objectId;
    @ApiModelProperty("对象名称快照")
    private String objectName;
    @ApiModelProperty("对象所属组织名称快照")
    private String objectOrgName;
}
