package com.huake.erp.wecom.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 分页查询企微离职客户继承操作日志请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ResignationHandoverOperationLogPageReqVo extends PageVO {

    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.ResignationHandoverOperationLogPageReqVo.orgBindId}")
    private Long orgBindId;

    /**
     * 可选的离职继承任务ID。
     */
    @ApiModelProperty("离职继承任务ID")
    private Long handoverTaskId;

    /**
     * 操作人或离职员工姓名关键词。
     */
    @ApiModelProperty("操作人或离职员工姓名")
    private String keyword;

    /**
     * 操作开始时间。
     */
    @ApiModelProperty("操作开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    /**
     * 操作结束时间。
     */
    @ApiModelProperty("操作结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;
}
