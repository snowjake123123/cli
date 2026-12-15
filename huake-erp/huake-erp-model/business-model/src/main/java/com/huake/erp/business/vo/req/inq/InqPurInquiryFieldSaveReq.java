package com.huake.erp.business.vo.req.inq;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * 采购询价单触发式保存入惨
 *
 * @author kimi
 * @since 2026-01-07
 */
@Data
@ApiModel(value = "InqPurInquiryFieldSaveReq", description = "采购询价单触发式保存入惨")
public class InqPurInquiryFieldSaveReq implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    
    @ApiModelProperty(value = "询价单id")
    private Long inquiryId;
    @NotNull(message = "业务类型不能为空")
    @ApiModelProperty("业务类型: 0采购询价单基本信息，1询价产品，2推荐产品，3报价信息")
    private Integer bizType;

    @NotNull(message = "主键ID不能为空")
    @ApiModelProperty("业务实体主键ID")
    private Long primaryKey;
    
    @ApiModelProperty("业务实体字段值")
    @NotEmpty(message = "业务实体字段值不能为空")
    private Map<String, String> fieldMap;
}
