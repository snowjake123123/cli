package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 面谈触发申请单扫描行（跑批内部载体，非前端契约）。
 *
 * <p>入职取本次审批关联档案，未新建档案时按申请身份信息匹配已有档案。
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkApplySourceVo", description = "面谈触发光源申请单扫描行")
public class HrTalkApplySourceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("申请单id")
    private String id;

    @ApiModelProperty("员工档案id(入职单匹配后回填,未匹配为空)")
    private Long employeeId;

    @ApiModelProperty("员工姓名(申请单姓名)")
    private String employeeName;

    /**
     * 面谈触发基准：入职为本次审批完成档案处理时间，其余申请为最近一次成功提交时间。
     */
    @ApiModelProperty("面谈业务触发时间")
    private Date triggerTime;

    @ApiModelProperty("手机号(入职单档案匹配键)")
    private String phone;

    @ApiModelProperty("个人邮箱(入职单档案匹配键)")
    private String personalEmail;

    @ApiModelProperty("证件类型(入职单档案匹配键)")
    private Integer idType;

    @ApiModelProperty("证件号(入职单档案匹配键)")
    private String idNo;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
