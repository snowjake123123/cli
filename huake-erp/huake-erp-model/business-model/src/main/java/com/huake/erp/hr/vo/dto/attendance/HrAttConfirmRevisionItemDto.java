package com.huake.erp.hr.vo.dto.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 预览阶段暂存的逐日修订项。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmRevisionItemDto {
    @ApiModelProperty("员工档案ID")
    private Long employeeId;
    @ApiModelProperty("业务日期")
    private Date bizDate;
    @ApiModelProperty("修订字段编码")
    private String itemCode;
    @ApiModelProperty("原值，分钟")
    private Integer oldValue;
    @ApiModelProperty("修订值，分钟")
    private Integer newValue;
    @ApiModelProperty("修订说明")
    private String reason;
}
