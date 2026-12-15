package com.huake.erp.co.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 工作报告中心-报告收件人返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecipientRespVo", description = "工作报告中心-报告收件人返回数据")
public class CoWrRecipientRespVo implements Serializable {

    @ApiModelProperty("收件人用户ID")
    private Long userId;

    @ApiModelProperty("收件人姓名")
    private String userName;

    @ApiModelProperty("身份 1负责审阅 2接收 3抄送")
    private Integer identity;

    @ApiModelProperty("身份名称")
    private String identityName;

    @ApiModelProperty("汇报链顺序")
    private Integer seq;

    @ApiModelProperty("是否已读")
    private Boolean readFlag;

    @ApiModelProperty("首次已读时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date firstReadTime;

    @ApiModelProperty("是否已审阅")
    private Boolean reviewFlag;

    @ApiModelProperty("审阅时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date reviewTime;
}
