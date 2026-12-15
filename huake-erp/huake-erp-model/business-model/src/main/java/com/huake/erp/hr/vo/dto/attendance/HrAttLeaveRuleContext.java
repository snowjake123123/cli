package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.entity.attendance.HrAttLeaveCover;
import com.huake.erp.hr.entity.attendance.HrAttLeaveHandover;
import com.huake.erp.hr.entity.attendance.HrAttLeavePrenatalRule;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 单次请假提交使用的规则与员工事实上下文。
 *
 * <p>上下文由规则快照服务一次性装载，校验器只读取上下文，禁止各自查询数据库。</p>
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Getter
@Setter
public class HrAttLeaveRuleContext {

    private HrAttApply apply;
    private HrAttLeave leave;
    private HrAttLeaveType leaveType;
    private HrAttGrantEmployeeDto employee;
    private List<HrAttLeaveCover> covers = Collections.emptyList();
    private List<HrAttLeaveHandover> handovers = Collections.emptyList();
    private Map<Long, HrAttGrantEmployeeDto> handoverEmployees = Collections.emptyMap();
    private List<HrAttLeavePrenatalRule> prenatalRules = Collections.emptyList();
    private Set<Integer> allowedDateTypes = Collections.emptySet();
    private Integer attachmentCount = 0;
    private Integer totalMinutes = 0;
    private Integer unitMinutes = 0;
    private BigDecimal durationValue;
    private Boolean applicable = false;
}
