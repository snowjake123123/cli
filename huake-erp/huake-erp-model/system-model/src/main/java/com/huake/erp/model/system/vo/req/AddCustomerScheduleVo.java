package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

@Data
@ToString(callSuper = true)
@ApiModel(value = "AddCustomerScheduleVo", description = "私海客户新增-日程信息信息表")
public class AddCustomerScheduleVo implements Serializable {

    @ApiModelProperty("客户id")
    private Long customerId;

    @ApiModelProperty("指派用户集合id")
    private List<Long> userIds;

    @ApiModelProperty("租户id")
    private Long tenantId;


    @ApiModelProperty("添加日程来源 参考ScheduleSourceEnum")
    private Integer scheduleSource;

}
