package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 企业微信ExternalCustomerRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ExternalCustomerRespVo {
    /**
     * 企微外部联系人镜像记录ID。
     */
    @ApiModelProperty("企微外部联系人ID")
    private Long externalCustomerId;
    /**
     * 企业微信外部联系人external_userid。
     */
    @ApiModelProperty("企业微信外部联系人external_userid")
    private String externalUserId;
    /**
     * 外部联系人名称。
     */
    @ApiModelProperty("客户名称")
    private String customerName;
    /**
     * 当前查看人应展示的客户备注名称。
     *
     * <p>当前跟进人优先使用自己的备注；其他查看人使用最早添加该客户的跟进人备注。</p>
     */
    @ApiModelProperty("外部联系人展示备注名称")
    private String remarkName;
    /**
     * 外部联系人头像地址。
     */
    @ApiModelProperty("外部联系人头像地址")
    private String avatarUrl;
    /**
     * 外部联系人性别：0未定义、1男性、2女性。
     */
    @ApiModelProperty("外部联系人性别：0未定义、1男性、2女性")
    private Integer gender;
    /**
     * 企业微信返回的第一个客户手机号。
     */
    @ApiModelProperty("客户手机号1")
    private String mobile1;
    /**
     * 企业微信返回的第二个客户手机号。
     */
    @ApiModelProperty("客户手机号2")
    private String mobile2;
    /**
     * 手机号来源，企微备注手机号不代表企微认证的客户本人手机号。
     */
    @ApiModelProperty("手机号来源")
    private String mobileSource;
    /**
     * 外部联系人所在企业名称。
     */
    @ApiModelProperty("客户企业名称")
    private String corpName;
    /**
     * 外部联系人所在企业全称。
     */
    @ApiModelProperty("客户企业全称")
    private String corpFullName;
    /**
     * 外部联系人职务。
     */
    @ApiModelProperty("客户职务")
    private String position;
    /**
     * 四类ERP档案关联摘要，包含有效关系和历史失效关系。
     */
    @ApiModelProperty("ERP四类档案关联关系")
    private List<ExternalCustomerRelationRespVo> relations = new ArrayList<>();
    /**
     * 客户状态：0正常、1已删除或不可见。
     */
    @ApiModelProperty("客户状态：0正常、1已删除或不可见")
    private Integer externalStatus;
    /**
     * 该客户在当前企微组织内的跟进人列表。
     */
    @ApiModelProperty("客户跟进人列表")
    private List<FollowRespVo> follows;
    /**
     * 最近一次同步时间。
     */
    @ApiModelProperty("最近一次同步时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date lastSyncTime;
}
