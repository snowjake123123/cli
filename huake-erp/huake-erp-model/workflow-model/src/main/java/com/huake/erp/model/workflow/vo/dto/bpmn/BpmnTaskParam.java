package com.huake.erp.model.workflow.vo.dto.bpmn;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * BPMN的流程节点自定义参数对象
 *
 * @author wangkai
 * @since 2023-02-28
 */
@Setter
@Getter
@ToString
public class BpmnTaskParam {
    /**
     * 参与人json, 长度4000
     * 内容格式：json, 长度4000
     * {
     * //type:审批人类型，author-发起人自己，user-指定人员, role-角色，direct_leader-直属主管，branch_leader-分管主管
     * "type":"author",
     * <p>
     * //value:审批人值，数组[]
     * //type=author时，value=[]
     * //type=user时，value的长度>=1，为所选用户id集合，[id,id...]
     * //type=role时，value的长度>=1，为所选角色id集合，[id,id...]
     * //type=direct_leader时，value的长度>=1，为所选主管级别集合，[1,2]
     * //type=branch_leader时，value的长度>=1，为所选主管级别集合，[1，2，3...]
     * "value":[],
     * }
     */
    private String assignee;
    /**
     * assigneeType: 参与方式，0-串签，1-会签，2-或签，3-比例签，默认0
     */
    private Integer assigneeType;
    /**
     * 比例值
     */
    private Integer proportion;
    /**
     * 拦截器
     */
    private String interceptor;
    /**
     * 前置触发器
     */
    private String frontTrigger;
    /**
     * 后置触发器
     */
    private String rearTrigger;

    /**
     * 提示信息
     */
    private String prompt;

    /**
     * 审批人为空时
     * 自动通过：AGREE
     * 自动拒绝：REJECT
     * 自动转交管理员：FORWARD_ADMIN
     * 自动转交总经理：FORWARD_GM
     * 指定人员审批：_USER#id
     */
    private String assigneeAbnormal;

    /**
     * 抄送人json, 长度4000
     * 内容格式：json, 长度4000
     * {
     * //type:审批人类型，author-发起人自己，user-指定人员, role-角色，direct_leader-直属主管，branch_leader-分管主管
     * "type":"author",
     * <p>
     * //value:审批人值，数组[]
     * //type=author时，value=[]
     * //type=user时，value的长度>=1，为所选用户id集合，[id,id...]
     * //type=role时，value的长度>=1，为所选角色id集合，[id,id...]
     * //type=direct_leader时，value的长度>=1，为所选主管级别集合，[1，2，3...]
     * //type=branch_leader时，value的长度>=1，为所选主管级别集合，[1，2，3...]
     * "value":[],
     * }
     */
    private String ccUser;
}
