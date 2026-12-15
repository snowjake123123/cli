package com.huake.erp.business.vo.resp;

import com.huake.erp.model.base.constants.CommonConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 跟单员信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-08-06
 */
@Getter
@Setter
@ToString
@ApiModel("跟单员信息")
public class BizOrderFollowerRespVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 6610785684199836068L;

    @ApiModelProperty("跟单员id")
    private Long followerId;

    @ApiModelProperty("跟单员名称")
    private String followerName;

    public BizOrderFollowerRespVO() {
        this.followerId = CommonConstants.SYSTEM_BY;
        this.followerName = null;
    }

    public BizOrderFollowerRespVO(Long followerId, String followerName) {
        this.followerId = followerId;
        this.followerName = followerName;
    }
}
