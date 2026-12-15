package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 数据报表公用查询条件
 *
 * @author lw
 * @date 2025/04/22
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "CrmDistributionStatisticReqVo", description = "客户分布查询条件")
public class CrmDistributionStatisticReqVo extends PermissionParamVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -54721879747532929L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("1-私海 2-新增 3-重点 4-公海 5-监管 6-我的收藏")
    private Integer customerType;

    @ApiModelProperty("按部门过滤")
    private List<Long> deptIds;

    @ApiModelProperty("按人员过滤")
    private List<Long> userIds;

    @ApiModelProperty("1-数量 2-占比")
    private Integer queryType;

    @ApiModelProperty(value = "组织id", hidden = true)
    private Long orgId;

    @ApiModelProperty(value = "当前用户", hidden = true)
    private Long currentUserId;

    @ApiModelProperty(value = "新客户展示时间范围", hidden = true)
    private Date newCustomerDate;

}
