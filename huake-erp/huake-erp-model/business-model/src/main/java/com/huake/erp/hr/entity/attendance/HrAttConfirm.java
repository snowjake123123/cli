package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤确认单主表。
 *
 * @author sunxk
 * @since 2026-10-13
 */
@Getter
@Setter
@TableName("hr_att_confirm")
@ApiModel("考勤确认单")
public class HrAttConfirm implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;
    @ApiModelProperty("确认单名称")
    private String confirmName;
    @ApiModelProperty("考勤月份")
    private String statMonth;
    @ApiModelProperty("数据截止时间")
    private Date dataDeadline;
    @ApiModelProperty("是否包含月份内离职人员")
    private Integer includeResignFlag;
    @ApiModelProperty("备注")
    private String remark;
    @ApiModelProperty("预览会话ID，最终提交幂等键")
    private String createRequestId;
    @ApiModelProperty("创建人ID")
    private Long createBy;
    @ApiModelProperty("创建时间")
    private Date createTime;
    @ApiModelProperty("修改人ID")
    private Long updateBy;
    @ApiModelProperty("修改时间")
    private Date updateTime;
    @ApiModelProperty("组织ID")
    private Long orgId;
    @ApiModelProperty("租户ID")
    private Long tenantId;
}
