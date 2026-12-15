package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.req.BizFileReq;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Size;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 考勤申请保存公共参数。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel(value = "HrAttApplySaveBaseReqVo", description = "考勤申请保存公共参数")
public abstract class HrAttApplySaveBaseReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 6557264491178803281L;

    @ApiModelProperty("申请ID，修改草稿时必填")
    private Long id;

    @ApiModelProperty("是否保存后立即提交审批：true提交审批，false或不传仅保存草稿")
    private Boolean submitFlag = false;

    @ApiModelProperty("审批模型ID，提交审批时必传；必须是当前组织已配置的提交审批流程，否则报错")
    private Long instanceId;

    @ApiModelProperty("客户端幂等请求号，首次保存必填")
    @Size(max = 64, message = "{Size.HrAttApplySaveBaseReqVo.clientRequestNo}")
    private String clientRequestNo;

    @ApiModelProperty("业务开始时间（请假小时制、外出、出差、加班统一到分钟；请假天制/半天制由单位化入参转换；补卡由补卡时间回填）")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("业务结束时间（请假小时制、外出、加班统一到分钟；请假天制/半天制由单位化入参转换；出差由行程半日回填；补卡为空）")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("申请原因")
    @Size(max = 500, message = "{Size.HrAttApplySaveBaseReqVo.reason}")
    private String reason;

    /**
     * 申请开始业务日的预览版本ID；补卡传目标节点版本，跨日计算仍由后端逐日选版。
     */
    @ApiModelProperty("考勤组版本ID")
    private Long groupVersionId;

    @ApiModelProperty("归属部门ID")
    private Long deptId;

    @ApiModelProperty("归属部门名称")
    private String deptName;

    @ApiModelProperty("申请附件；新增、删除和修改关系均通过统一文件服务处理")
    private BizFileReq fileReq;

}
