package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 测试环境服务器操作系统时间设置请求。
 *
 * @author 杨海生
 * @since 2026-11-02
 */
@Getter
@Setter
@ApiModel(value = "SystemTimeSetReqVo", description = "测试服务器时间设置请求")
public class SystemTimeSetReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 目标北京时间，yyyy-MM-dd HH:mm:ss，年份 2000—2099；不传或空白则检查并恢复网络校时。
     */
    @ApiModelProperty(value = "目标北京时间，yyyy-MM-dd HH:mm:ss；不传或空白则自动校时", example = "2026-11-10 09:00:00")
    private String systemTime;
}
