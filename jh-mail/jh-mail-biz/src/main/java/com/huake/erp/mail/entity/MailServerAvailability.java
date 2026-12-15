package com.huake.erp.mail.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 邮箱服务器可用性实体
 *
 * @author 杨海生
 * @since 2025-7-28
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("mail_server_availability")
@ApiModel(value = "MailServerAvailability", description = "邮箱服务器可用性")
public class MailServerAvailability {

    /**
     * 主键ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 邮箱品牌ID，关联m_mail_brand表
     */
    @ApiModelProperty("邮箱品牌ID")
    private Long mailBrandId;

    /**
     * 测试类型：domestic（国内）、overseas（国外）
     */
    @ApiModelProperty("测试类型")
    private String testType;

    /**
     * 测试耗时（毫秒），不可达时为-1
     */
    @ApiModelProperty("测试耗时（毫秒）")
    private Long testDuration;

    /**
     * 测试结果：success（成功）、timeout（超时）、unreachable（不可达）、error（错误）
     */
    @ApiModelProperty("测试结果")
    private String testResult;

    /**
     * 测试序号，表示第几次测试
     */
    @ApiModelProperty("测试序号")
    private Integer testSequence;

    /**
     * 测试Id,用于标记同一次国内国外标记
     */
    @ApiModelProperty("测试Id")
    private Long testId;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

}
