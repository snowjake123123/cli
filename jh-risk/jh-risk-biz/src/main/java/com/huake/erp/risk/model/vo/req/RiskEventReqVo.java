package com.huake.erp.risk.model.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.List;

/**
 * 风控-事件查询VO
 *
 * @author workbuddy
 * @since 2026-07-30
 */
@Setter
@Getter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "RiskEventReqVo", description = "风控-事件查询VO")
public class RiskEventReqVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 6621394728104937574L;

    @ApiModelProperty("事件状态 BLOCKED/UNLOCKED/AUTO_UNLOCKED/NOTIFY_ONLY/PENDING_CHALLENGE/CHALLENGE_PASSED/NOTIFIED/CANCELLED")
    private String status;

    @ApiModelProperty("状态集合，多状态筛选(全部/拦截中/待验证/已通知/已解除/验证通过)")
    private List<String> statusList;

    @ApiModelProperty("通知状态 NONE/SUCCESS/FAILED")
    private String notifyStatus;

    @ApiModelProperty("人机验证类型 SLIDER/IMAGE")
    private String challengeType;

    @ApiModelProperty("触发用户ID")
    private Long userId;

    @ApiModelProperty("部门ID")
    private Long deptId;

    @ApiModelProperty("受控模块ID")
    private Long moduleId;

    @ApiModelProperty("触发开始时间 yyyy-MM-dd HH:mm:ss")
    private String startTime;

    @ApiModelProperty("触发结束时间 yyyy-MM-dd HH:mm:ss")
    private String endTime;

    @ApiModelProperty("关键字(用户姓名/账号/所属部门/模块名)")
    private String keyword;

    @ApiModelProperty("姓名漏斗多选")
    private List<String> userNameList;

    @ApiModelProperty("所属部门漏斗多选")
    private List<String> deptNameList;

    @ApiModelProperty("受控模块漏斗多选")
    private List<String> moduleNameList;

    @ApiModelProperty("排序字段 lockUntil/triggerTime")
    private String sortColumn;

    @ApiModelProperty("排序方向 asc/desc")
    private String sortOrder;

    @ApiModelProperty("组织ID（服务端从登录上下文注入，前端无需传）")
    private Long orgId;

}
