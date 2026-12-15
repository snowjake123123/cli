package com.huake.erp.mail.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件负载均衡实例响应信息
 *
 * @author 杨海生
 * @since 2026-07-21
 */
@Data
@ApiModel(value = "MailLoadBalancerInstanceRespVo", description = "邮件负载均衡实例响应信息")
public class MailLoadBalancerInstanceRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("服务名称")
    private String serviceName;

    @ApiModelProperty("Nacos节点名称")
    private String nodeName;

    @ApiModelProperty("实例IP")
    private String ip;

    @ApiModelProperty("实例端口")
    private Integer port;

    @ApiModelProperty("进程ID")
    private Long processId;

    @ApiModelProperty("进程启动时间戳，单位毫秒")
    private Long processStartTime;

    @ApiModelProperty("实例响应时间戳，单位毫秒")
    private Long responseTime;
}
