package com.huake.erp.model.edm.vo.umail.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * UMail活动分页查询请求
 *
 * @author lwk
 * @since 2026-01-07
 */
@Data
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmUmailCampaignPageReq", description = "UMail活动分页查询请求")
public class EdmUmailCampaignPageReq extends PageVO {

    @Serial
    private static final long serialVersionUID = 7291157706445990302L;

    @ApiModelProperty("查询范围：1我的活动 2团队活动")
    private Integer userType;

    @ApiModelProperty("活动类型漏斗：0普通营销 1AB测试")
    private List<Integer> abEnabledList;

    @ApiModelProperty("活动状态漏斗：0草稿 1发送中 2已暂停 3已结束")
    private List<Integer> statusList;

    @ApiModelProperty("创建人列表")
    private List<Long> createByList;

    @ApiModelProperty("活动ID")
    private List<Long> idList;

    @ApiModelProperty("创建时间-起始")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("创建时间-截止")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;
}
