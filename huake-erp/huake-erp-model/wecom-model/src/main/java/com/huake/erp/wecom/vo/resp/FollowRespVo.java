package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 企业微信FollowRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class FollowRespVo {
    /**
     * 企微内部员工镜像记录ID。
     */
    @ApiModelProperty("企微内部员工ID")
    private Long internalUserId;
    /**
     * 企微内部员工名称。
     */
    @ApiModelProperty("企微内部员工名称")
    private String internalUserName;
    /**
     * 跟进人设置的客户备注。
     */
    @ApiModelProperty("客户备注")
    private String remark;
    /**
     * 跟进人设置的客户描述。
     */
    @ApiModelProperty("客户描述")
    private String description;
    /**
     * 添加时间。
     */
    @ApiModelProperty("添加时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date followCreateTime;
    /**
     * 跟进关系状态：0正常、1已删除、2待接替。
     */
    @ApiModelProperty("跟进关系状态：0正常、1已删除、2待接替")
    private Integer followStatus;
    /**
     * 是否在职：0否、1是。
     */
    @ApiModelProperty("是否在职：0否、1是")
    private Integer isActive;
    /**
     * 企业微信客户标签快照JSON。
     */
    @ApiModelProperty("客户标签快照JSON")
    private String tagsJson;
}
