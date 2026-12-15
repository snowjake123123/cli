package com.huake.erp.hr.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.hr.vo.resp.HrTalkAttendeeVo;
import com.huake.erp.hr.vo.resp.HrTalkRelationUpsertVo;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 面谈任务新增/编辑请求
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkTaskUpsertVo", description = "面谈任务新增/编辑请求")
public class HrTalkTaskUpsertVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID(编辑必填,新增为空)")
    private Long id;

    @NotNull(message = "面谈场景不能为空")
    @ApiModelProperty("面谈场景: 1-11")
    private Integer scene;

    /**
     * 新增及待面谈编辑时必填且限员工档案所属部门；进行中忽略传值，保留任务快照。
     */
    @ApiModelProperty("所属部门id(新增及待面谈编辑必填；进行中忽略传值并保留快照)")
    private Long deptId;

    /**
     * 新增及待面谈编辑时必填；进行中忽略传值，保留员工档案ID、姓名及绑定账号快照。
     */
    @ApiModelProperty("被面谈人员工档案id(新增及待面谈编辑必填；进行中忽略传值并保留快照)")
    private Long intervieweeId;

    @NotNull(message = "主谈人不能为空")
    @ApiModelProperty("主谈人账号id")
    private Long interviewerId;

    @ApiModelProperty("计划开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date planStartTime;

    @ApiModelProperty("计划结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date planEndTime;

    @ApiModelProperty("面谈地点(自由文本,最终提交时必填)")
    private String place;

    @ApiModelProperty("面谈记录富文本(最终提交时必填)")
    private String recordContent;

    @ApiModelProperty("高风险: 0 否 1 是(默认0)")
    private Integer highRisk;

    @ApiModelProperty("需要签字确认: 0 否 1 是(默认0)")
    private Integer needSign;

    @ApiModelProperty("旁听人集合(选填)")
    private List<HrTalkAttendeeVo> attendees;

    @ApiModelProperty("关联对象集合(选填)")
    private List<HrTalkRelationUpsertVo> relations;

    @ApiModelProperty("附件(系统统一附件请求)")
    private BizFileReq fileReq;

    @ApiModelProperty("防重已确认继续新增(前端二次确认后置true,服务端跳过防重校验,不入库)")
    private Boolean duplicateConfirmed;
}
