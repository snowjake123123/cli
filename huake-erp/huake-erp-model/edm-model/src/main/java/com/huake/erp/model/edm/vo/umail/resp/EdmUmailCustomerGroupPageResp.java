package com.huake.erp.model.edm.vo.umail.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 客群分页响应
 *
 * @author lwk
 * @since 2026-03-19
 */
@Setter
@Getter
@ApiModel(value = "EdmUmailCustomerGroupPageResp", description = "客群分页响应")
public class EdmUmailCustomerGroupPageResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -4041068668125088686L;

    @ApiModelProperty("客群ID")
    private Long id;

    @ApiModelProperty("客群名称")
    private String name;

    @ApiModelProperty("类型：1静态 2动态")
    private Integer type;

    @ApiModelProperty("描述")
    private String description;

    @ApiModelProperty("邮箱数量")
    private Integer emailCount;

    @ApiModelProperty("打开数量")
    private Integer openCount;

    @ApiModelProperty("点击数量")
    private Integer clickCount;

    @ApiModelProperty("订阅数量")
    private Integer subCount;

    @ApiModelProperty("退订数量")
    private Integer unsubCount;

    @ApiModelProperty("异常数量")
    private Integer exceptionCount;

    @ApiModelProperty("活动数量")
    private Integer campaignCount;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("更新人")
    private Long updateBy;

    @ApiModelProperty("更新人姓名")
    private String updateName;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("共享用户名称列表")
    private List<String> shareUserNames;
}
