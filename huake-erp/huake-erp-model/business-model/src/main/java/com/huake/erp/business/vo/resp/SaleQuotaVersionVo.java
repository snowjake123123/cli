package com.huake.erp.business.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 公司目标-版本
 *
 * @author kimi
 * @since 2025-11-21
 **/
@Setter
@Getter
@ApiModel(value = "SaleQuotaVersionVo", description = "公司目标表-版本")
public class SaleQuotaVersionVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 4023138033282240748L;

    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "公司ID")
    private Long orgId;

    @ApiModelProperty(value = "目标年份")
    private Integer year;

    @ApiModelProperty(value = "版本名称")
    private String version;
    
    @ApiModelProperty(value = "操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operateTime;
    
    @ApiModelProperty(value = "操作人")
    private String operateName;
}
