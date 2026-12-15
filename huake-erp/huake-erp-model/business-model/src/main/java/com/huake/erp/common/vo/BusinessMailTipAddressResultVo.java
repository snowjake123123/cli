package com.huake.erp.common.vo;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 邮件发件人、收件人信息提示信息
 *
 * @author heyangyang
 * @since 2026-07-10
 */

@Getter
@Setter
public class BusinessMailTipAddressResultVo implements Serializable {

    @ApiModelProperty("邮件地址")
    private String mail;

    @ApiModelProperty("邮件昵称")
    private String mailNickname;

    @ApiModelProperty("数量")
    private Integer count;

    @ApiModelProperty("档案信息")
    private List<BusinessTipArchiveRespVo> archiveList;

}
