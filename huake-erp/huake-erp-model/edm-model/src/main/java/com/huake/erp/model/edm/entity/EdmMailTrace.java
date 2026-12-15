package com.huake.erp.model.edm.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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
 * @author xiaokang
 * @since 2024-07-19
 */
@Setter
@Getter
@ToString
@TableName(value = "edm_mail_trace")
@ApiModel(value = "EdmMailTrace", description = "EDM邮件已读追踪-实体类")
public class EdmMailTrace implements Serializable {

    @Serial
    private static final long serialVersionUID = 543450229964129383L;

    @ApiModelProperty("追踪邮件id")
    @TableId
    private Long recordId;

    @ApiModelProperty("追踪记录id")
    private Long sendId;

    @ApiModelProperty("阅读时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date readTime;

    @ApiModelProperty("阅读ip地址")
    private String ipAddress;

    @ApiModelProperty("阅读ip所在地")
    private String ipLocation;

}