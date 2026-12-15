package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;

/**
 * 行政考勤-工作签到记录分页请求（POST /sign-in/page）。
 *
 * <p>默认最近7个自然日、scope=1我的；scope=2团队按用户DataScope权限过滤。</p>
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("行政考勤-工作签到记录分页请求")
public class HrAttSignInPageReqVo extends HrAttSignInScopeReqVo {

    @ApiModelProperty("签到起始时间（含），默认结束日之前6日的00:00，UTC+8")
    private Date startDate;

    @ApiModelProperty("签到结束时间（含），默认今天末尾，UTC+8")
    private Date endDate;

    @ApiModelProperty("状态筛选（多选）：1签到中 2正常 3异常；空=全部")
    private List<Integer> statuses;

    /**
     * 拜访对象类型多选，-99匹配未填写类型的记录，可与普通类型组合；不传或空集合不筛选。
     */
    @ApiModelProperty("拜访对象类型筛选（多选）：58客户档案 59供货商 60承运商 61服务商 82线索 -99无拜访类型；空=全部")
    private List<Integer> objectTypes;

    @ApiModelProperty("数据范围：1我的（默认） 2团队")
    private Integer scope;

    @ApiModelProperty("签到人动态漏斗")
    private List<Long> userIds;
}
