package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.List;

@Getter
@Setter
@ApiModel("客户日程列表page Vo")
@NoArgsConstructor
@AllArgsConstructor
public class CustomerSysScheduleReqVo extends PageVO {
    @ApiModelProperty("用户id")
    private Long userId;

    @ApiModelProperty("客户id")
    @NotNull(message = "{NotNull.CustomerSysScheduleReqVo.customerId}")
    private Long customerId;

    @ApiModelProperty("业务类型")
    private Integer businessType;

    @ApiModelProperty("登陆人日程状态 0未完成 1已完成")
    private List<Integer> statusList;

    @ApiModelProperty("执行时间排序调整 asc 升序 desc 降序")
    private String executeTimeSort;

    @ApiModelProperty("创建时间排序调整 asc 升序 desc 降序")
    private String createTimeSort;

    @ApiModelProperty(hidden = true)
    private Date startDate;

}
