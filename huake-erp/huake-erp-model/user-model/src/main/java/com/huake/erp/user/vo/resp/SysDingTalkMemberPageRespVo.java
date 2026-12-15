package com.huake.erp.user.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 钉钉成员分页响应VO
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
public class SysDingTalkMemberPageRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("钉钉用户编号")
    private String dingUserId;

    @ApiModelProperty("钉钉用户姓名")
    private String memberName;

    @ApiModelProperty("绑定状态：1未绑定 2已绑定")
    private Integer bindingStatus;

    @ApiModelProperty("绑定主键id")
    private Long bindId;

    @ApiModelProperty("绑定的久火用户编号")
    private String userCode;

    @ApiModelProperty("绑定的久火员工工号")
    private String userNo;

    @ApiModelProperty("绑定的久火用户姓名")
    private String userName;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;
}
