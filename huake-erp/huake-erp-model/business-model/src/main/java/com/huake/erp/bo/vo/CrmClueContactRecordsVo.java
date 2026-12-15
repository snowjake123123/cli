package com.huake.erp.bo.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 客户跟进记录线索联系记录Vo
 *
 * @author lwk
 * @date 2025/03/28
 */
@Setter
@Getter
@ApiModel(value = "CrmClueContactRecordsVo", description = "客户跟进记录线索联系记录Vo")
public class CrmClueContactRecordsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 主键信息id
     */
    @ApiModelProperty(name = "id", value = "主键信息id")
    private Long id;

    /**
     * 线索数据id
     */
    @ApiModelProperty(name = "clueId", value = "线索数据id")
    private Long clueId;

    /**
     * 主题(客户联系记录显示用)
     */
    @ApiModelProperty(name = "theme", value = "主题")
    private String theme;
    /**
     * 发布回复内容
     */
    @ApiModelProperty(name = "releaseReplyContent", value = "发布回复内容")
    private String releaseReplyContent;

    @ApiModelProperty("红旗标志")
    private Boolean redFlag;

    /**
     * 组织id
     */
    @ApiModelProperty(name = "orgId", value = "组织id")
    private Long orgId;
    /**
     * 联系人名称
     */
    private String contactName;

    /**
     * 联系人名称
     */
    private String phone;

    @ApiModelProperty(value = "创建人")
    private Long createBy;
    /**
     * 创建人名称
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
