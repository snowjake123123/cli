package com.huake.erp.bp.vo.resp;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 业务伙伴联系记录信息响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-04
 */
@Getter
@Setter
@ToString
@ApiModel("业务伙伴联系记录信息响应实体类")
public class BpContactRecordRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -4069317640134744187L;

    @ApiModelProperty("记录id")
    private Long recordId;

    @ApiModelProperty("记录类型；1：邮件记录，2：联系记录")
    private Integer recordType;

    @ApiModelProperty("关联id，供货商/承运商/服务商id")
    private Long objId;

    @ApiModelProperty("关联类型")
    private Integer objType;

    @ApiModelProperty("记录主题")
    private String recordTheme;

    @ApiModelProperty("联系人id")
    private Long contactId;

    @ApiModelProperty("联系人姓名")
    private String contactName;

    @ApiModelProperty("联系方式id")
    private Long contactType;

    @ApiModelProperty("联系方式名称")
    private String contactTypeName;

    @ApiModelProperty("联系ID")
    private String contactNum;

    @ApiModelProperty("跟进方式")
    private Long followUpModeId;

    @ApiModelProperty("跟进方式名称")
    private String followUpModeName;

    @ApiModelProperty("联系方向;1:进，2:出")
    private Integer isInto;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @TableField("end_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("创建时间")
    @TableField("create_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("跟进内容")
    private String content;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建人姓名")
    private String createName;

    @ApiModelProperty("附件信息")
    private List<BizFileResp> attachmentFileList;

}
