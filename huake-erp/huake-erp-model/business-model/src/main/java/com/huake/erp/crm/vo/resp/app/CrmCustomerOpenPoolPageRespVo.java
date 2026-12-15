package com.huake.erp.crm.vo.resp.app;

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
 * 移动端公海客户类型列表数据返回
 *
 * @author heyangyang
 * @since 2024-01-31
 */
@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "CrmCustomerOpenPoolPageRespVo", description = "移动端公海客户列表返回")
public class CrmCustomerOpenPoolPageRespVo extends CrmCustomerBaseAppRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 3783277237247577925L;
    
    /**
     * 释放日期
     */
    @ApiModelProperty("释放日期")
    @JsonFormat(pattern = "yyyy/MM/dd", timezone = "GMT+8")
    private Date releaseDate;

    /**
     * 释放原因
     */
    @ApiModelProperty("释放原因")
    private String reason;

    @ApiModelProperty("公海客户最后的分管人Id")
    private Long userId;

    @ApiModelProperty("公海客户最后的分管人名称")
    private String realName;
}