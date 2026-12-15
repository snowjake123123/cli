package com.huake.erp.crm.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 联系记录返回数据
 *
 * @author heyangyang
 * @since 2023-04-18
 */

@Getter
@Setter
@ApiModel(value = "CrmContactRecordRespVo", description = "CrmContactRecordRespVo对象")
public class CrmContactRecordRespVo implements Serializable {
    /**
     * 联系记录id
     */
    @ApiModelProperty(value = "联系记录id")
    private Long recordId;

    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    private Long customerId;

    /**
     * 记录主题
     */
    @ApiModelProperty(value = "记录主题")
    private String recordTheme;

    /**
     * 联系人id
     */
    @ApiModelProperty(value = "联系人id")
    private Long contactId;

    /**
     * 联系方式; 取辅助资料-联系方式
     */
    @ApiModelProperty(value = "联系方式; 取辅助资料-联系方式")
    private Long contactType;

    /**
     * 联系方式类型名称
     */
    @ApiModelProperty(value = "联系方式类型名称")
    private String contactTypeName;

    /**
     * 联系ID(联系方式的具体值)
     */
    @ApiModelProperty(value = "联系ID(联系方式的具体值)")
    private String contactNum;

    /**
     * 跟进方式;调取辅助资料
     */
    @ApiModelProperty(value = "跟进方式id")
    private Long followUpModeId;

    /**
     * 跟进方式名称
     */
    @ApiModelProperty(value = "跟进方式名称")
    private String followUpModeName;

    /**
     * 是否包含附件
     */
    @ApiModelProperty("是否包含附件")
    private Boolean hasAttachment;

    /**
     * 联系方向;1:进，2:出
     */
    @ApiModelProperty(value = "联系方向;1:进，2:出")
    private Integer isInto;


    @ApiModelProperty("红旗标志")
    private Boolean redFlag = false;

    /**
     * 开始时间;打开页面时的当前时间
     */
    @ApiModelProperty(value = "开始时间;打开页面时的当前时间 时间格式：yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    /**
     * 结束时间
     */
    @ApiModelProperty("结束时间 时间格式：yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    /**
     * 跟进内容
     */
    @ApiModelProperty("跟进内容")
    private String content;

    /**
     * 联系人姓名
     */
    @ApiModelProperty("联系人姓名")
    private String contactName;

    /**
     * 创建人姓名
     */
    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("更新人")
    private Long updateBy;

    @ApiModelProperty("更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    @ApiModelProperty("逻辑删除标志")
    private Integer deleteFlag;

    @ApiModelProperty("租户id")
    private Long tenantId;
}
