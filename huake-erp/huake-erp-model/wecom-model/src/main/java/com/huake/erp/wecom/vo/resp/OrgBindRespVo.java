package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 企业微信OrgBindRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class OrgBindRespVo {
    /**
     * ERP组织与企微组织绑定ID。
     */
    @ApiModelProperty("ERP组织与企微组织绑定ID")
    private Long orgBindId;
    /**
     * ERP组织ID。
     */
    @ApiModelProperty("ERP组织ID")
    private Long orgId;
    /**
     * 企微自建应用配置ID。
     */
    @ApiModelProperty("企微应用配置ID")
    private Long corpAppId;
    /**
     * 已绑定的企业微信CorpID。
     */
    @ApiModelProperty("企业微信CorpID")
    private String corpId;
    /**
     * 已绑定的企微企业名称。
     */
    @ApiModelProperty("企微企业名称")
    private String corpName;
    /**
     * 绑定状态：0待激活、1已绑定、2连接异常、3已解绑。
     */
    @ApiModelProperty("绑定状态：0待激活、1已绑定、2连接异常、3已解绑")
    private Integer bindStatus;
    /**
     * 企微应用回调验证状态。
     */
    @ApiModelProperty("回调状态：0未配置、1待验证、2已验证、3验证失败")
    private Integer callbackStatus;
    /**
     * 同步状态：0未同步、1同步中、2成功、3部分成功、4失败。
     */
    @ApiModelProperty("同步状态：0未同步、1同步中、2成功、3部分成功、4失败")
    private Integer syncStatus;
    /**
     * 创建绑定关系的时间。
     */
    @ApiModelProperty("绑定确认时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date bindTime;
    /**
     * 企微回调验证成功并激活绑定的时间。
     */
    @ApiModelProperty("激活时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date activateTime;
    /**
     * 最近一次全量同步成功时间。
     */
    @ApiModelProperty("最近一次全量同步成功时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lastFullSyncTime;
}
