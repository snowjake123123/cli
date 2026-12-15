package com.huake.erp.bp.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 新增完成后响应参数
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString
@ApiModel("新增完成后响应参数")
public class BusinessPartnerInsertRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1599145112990482767L;

    @ApiModelProperty("供货商/承运商/业务伙伴 id")
    private Long bpId;

    @ApiModelProperty("供货商/承运商/业务伙伴 编码")
    private String bpCode;

}
