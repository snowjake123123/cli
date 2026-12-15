package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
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
 * 面谈任务分页查询请求（可见性条件 userId/userIdsPermission 由 Service 组装写入基类，非前端传参）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkTaskPageReqVo", description = "面谈任务分页查询请求")
public class HrTalkTaskPageReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("面谈状态筛选(为空表示全部任务，与左侧全部任务同口径)")
    private List<Integer> statuses;

    @ApiModelProperty("左侧状态分类(0 全部任务 1 待面谈 2 进行中 3 待确认 4 已完成 5 已取消，未传/0=全部)")
    private Integer category;

    @ApiModelProperty("面谈场景筛选")
    private List<Integer> scenes;

    @ApiModelProperty("所属部门筛选(漏斗动态)")
    private List<Long> deptIds;

    @ApiModelProperty("主谈人筛选(漏斗动态,账号id)")
    private List<Long> interviewerIds;

    @ApiModelProperty("被面谈人筛选(漏斗动态,员工档案id)")
    private List<Long> intervieweeIds;

    @ApiModelProperty("创建人筛选(漏斗动态,账号id,-1系统生成)")
    private List<Long> createBys;

    /**
     * 计划开始时间-起
     */
    @ApiModelProperty("计划开始时间-起")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date planStartTimeBegin;

    /**
     * 计划开始时间-止
     */
    @ApiModelProperty("计划开始时间-止")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date planStartTimeEnd;

    /**
     * 时间筛选维度（前端时间下拉：0 计划开始 1 计划结束 2 实际开始 3 实际结束 4 创建时间，默认 0）
     */
    @ApiModelProperty("时间筛选维度(0 计划开始 1 计划结束 2 实际开始 3 实际结束 4 创建时间，默认0)")
    private Integer timeField;

    /**
     * 通用时间区间-起（按 timeField 切查询列，兼容旧 planStartTimeBegin/End）
     */
    @ApiModelProperty("通用时间区间-起")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date timeBegin;

    /**
     * 通用时间区间-止
     */
    @ApiModelProperty("通用时间区间-止")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date timeEnd;

    @ApiModelProperty("全量数据例外(Service按数据权限范围含最大权限标识0填充,非前端传参)")
    private Boolean allDataPermission;

    /**
     * 漏斗关键字是否命中空文案(Service按i18n空文案判定,用于空桶搜索兜底,非前端传参)
     */
    @ApiModelProperty("漏斗关键字是否命中空文案(Service填充,非前端传参)")
    private Boolean funnelKeywordHitsEmpty;

    /**
     * 漏斗关键字是否命中系统创建文案(Service按i18n系统创建文案判定,用于-1系统生成参与漏斗搜索,非前端传参)
     */
    @ApiModelProperty("漏斗关键字是否命中系统创建文案(Service填充,非前端传参)")
    private Boolean fuzzyQuerySystemCreate;
}
