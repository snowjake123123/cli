package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 日志表
 *
 * @author liuzhouyang
 * @since 2023-01-01
 */
@Getter
@Setter
@ToString
public class SysLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 编号
     */
    @TableId(value = "log_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("日志编号")
    private Long logId;

    @ApiModelProperty("链路id")
    private String traceId;

    /**
     * 日志类型
     */
    @NotBlank(message = "{NotBlank.SysLog.logType}")
    @ApiModelProperty("日志类型")
    private String logType;

    /**
     * 日志标题
     */
    @NotBlank(message = "{NotBlank.SysLog.logTitle}")
    @ApiModelProperty("日志标题")
    private String logTitle;

    /**
     * 操作IP地址
     */
    @ApiModelProperty("操作ip地址")
    private String remoteAddr;

    /**
     * 用户浏览器
     */
    @ApiModelProperty("用户代理")
    private String userAgent;

    /**
     * 请求URI
     */
    @ApiModelProperty("请求uri")
    private String requestUri;

    /**
     * 操作方式
     */
    @ApiModelProperty("操作方式")
    private String method;

    /**
     * 操作提交的数据
     */
    @ApiModelProperty("数据")
    private String params;

    /**
     * 执行时间
     */
    @ApiModelProperty("方法执行时间")
    private Long time;
    /**
     * 异常信息
     */
    @ApiModelProperty("异常信息")
    private String exception;


    @ApiModelProperty("逻辑删除标志")
    @TableLogic
    private Integer deleteFlag;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("创建人")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("更新人")
    private Long updateBy;

    @ApiModelProperty("更新时间")
    private Date updateTime;

}
