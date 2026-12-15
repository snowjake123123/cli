package com.huake.erp.bp.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 业务伙伴跟进记录全部信息列表实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-06
 */
@Getter
@Setter
@ToString
@ApiModel("业务伙伴跟进记录全部信息列表实体类")
public class BpFollowUpRecordRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -96079235094552887L;

    @ApiModelProperty("记录类型；1：邮件记录，2：联系记录")
    private Integer recordType;

    @ApiModelProperty("邮件id/联系记录id")
    private Long recordId;

    @ApiModelProperty("邮箱账号id")
    private Long accountId;

    @ApiModelProperty("邮件/联系 主题")
    private String subject;

    @ApiModelProperty("发件人/记录人 信息")
    private String userInfo;

    @ApiModelProperty("联系人名称信息")
    private String contactName;

    @ApiModelProperty("创建时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @ApiModelProperty("是否已读")
    private Boolean isSeen = false;

    @ApiModelProperty("是否重要邮件")
    private Boolean redFlag = false;

    @ApiModelProperty("是否包含附件")
    private Boolean hasAttachment;

    @ApiModelProperty("联系方向;1:进，2:出")
    private Integer isInto;

    @ApiModelProperty("是否分发来源的邮件")
    private Boolean isDispense = false;

    @ApiModelProperty("类型 1-分发 2-归并")
    private Integer dispenseType;

    @ApiModelProperty("是否被分发 即源邮件分发给别人 对源邮件的状态叫被分发")
    private Boolean isBeDispense;

    @ApiModelProperty("被分发类型 1-分发 2-归并")
    private Integer beDispenseType;

    @ApiModelProperty("是否归并 默认否")
    private Boolean isMerger = false;

}
