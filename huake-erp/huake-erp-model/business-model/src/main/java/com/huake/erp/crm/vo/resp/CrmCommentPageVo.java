package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 客户点评信息响应视图类
 *
 * @author code-y
 * @version 1.0
 * @since 2022-11-30
 */
@Setter
@Getter
@ToString
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "客户点评信息响应视图类")
public class CrmCommentPageVo extends BaseModel {

    /**
     * 点评id
     */
    @ApiModelProperty("点评id")
    private Long id;

    /**
     * 客户id
     */
    @ApiModelProperty("客户id")
    private Long customerId;

    /**
     * 点评内容
     */
    @ApiModelProperty("点评内容")
    private String commentContent;

    /**
     * 头像的路径
     */
    @ApiModelProperty("头像的路径")
    private String userAvatar;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    /**
     * 更新人姓名
     */
    @ApiModelProperty("更新人姓名")
    private String updateName;

    /**
     * 更新时间
     */
    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

}
