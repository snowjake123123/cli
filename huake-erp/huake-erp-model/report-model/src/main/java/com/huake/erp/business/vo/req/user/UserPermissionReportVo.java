package com.huake.erp.business.vo.req.user;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PermissionParamVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 报表权限控制层信息获取
 *
 * @author heyangyang
 * @since 2025-04-22
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "UserPermissionReportVo", description = "数据报表公用查询条件")
public class UserPermissionReportVo extends PermissionParamVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3439550616664527573L;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startDate;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endDate;

    @ApiModelProperty("选择的用户信息")
    private List<Long> userIdList;

    @ApiModelProperty("部门id集合")
    private List<Long> deptIdList;

    @ApiModelProperty("组织信息")
    private Long orgId;

    @ApiModelProperty("是否根据时间过滤人员信息 一些报表需要精确到时间范围内有效人员(包含离职的) 有些报表不需要 则不用查询")
    private Boolean timeRangeFilter = true;

}
