package com.huake.erp.hr.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 面谈规则分页查询请求
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRulePageReqVo", description = "面谈规则分页查询请求")
public class HrTalkRulePageReqVo extends PageVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 启用状态筛选: 1 启用 2 停用 */
    @ApiModelProperty("启用状态筛选: 1 启用 2 停用")
    private Integer enableStatus;

    /** 启用状态筛选(漏斗多选): 1 启用 2 停用 */
    @ApiModelProperty("启用状态筛选(漏斗多选): 1 启用 2 停用")
    private List<Integer> enableStatuses;

    /** 面谈场景筛选(漏斗多选): 1-11 */
    @ApiModelProperty("面谈场景筛选(漏斗多选): 1-11")
    private List<Integer> scenes;

    /** 触发申请筛选(漏斗多选): 1 入职申请 2 转正申请 3 晋升调动申请 4 离职申请 5 绩改申请 */
    @ApiModelProperty("触发申请筛选(漏斗多选): 1 入职申请 2 转正申请 3 晋升调动申请 4 离职申请 5 绩改申请")
    private List<Integer> triggerApplies;

    /** 主谈人类型筛选(漏斗多选): 1 直属主管 2 部门负责人 3 指定人员 */
    @ApiModelProperty("主谈人类型筛选(漏斗多选): 1 直属主管 2 部门负责人 3 指定人员")
    private List<Integer> interviewerTypes;
}
