package com.huake.erp.user.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 钉钉组织详情响应VO
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
public class SysDingTalkOrgDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("钉钉组织绑定ID")
    private Long id;

    @ApiModelProperty("组织名称")
    private String orgName;

    @ApiModelProperty("钉钉企业CorpId")
    private String dingCorpId;

    @ApiModelProperty("钉钉企业名称")
    private String dingCorpName;

    @ApiModelProperty("绑定状态")
    private Integer bindStatus;

    @ApiModelProperty("钉钉应用Client ID")
    private String clientId;

    @ApiModelProperty("钉钉应用Client Secret")
    private String clientSecret;

    @ApiModelProperty("最近同步时间")
    private Date lastSyncTime;

    @ApiModelProperty("最近同步状态")
    private Integer lastSyncStatus;

    @ApiModelProperty("最近同步错误码")
    private String lastSyncErrorCode;

    @ApiModelProperty("最近同步错误信息")
    private String lastSyncErrorMessage;
}
