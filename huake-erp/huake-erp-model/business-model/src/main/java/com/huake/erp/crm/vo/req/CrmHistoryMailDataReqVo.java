package com.huake.erp.crm.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 处理客户邮件关系请求参数
 *
 * @author heyangyang
 * @since 2023-03-21
 */
@Getter
@Setter
@ApiModel(value = "CrmHistoryMailDataReqVo", description = "处理客户邮件关系请求参数")
public class CrmHistoryMailDataReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 878585595462304427L;

    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty("租户id")
    private Long tenantId;

    @ApiModelProperty("开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("写入的表名")
    private String tableName;
}
