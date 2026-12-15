package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 消息数据传递
 *
 * @author heyangyang
 * @since 2026-06-01
 */

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MessageBillResp implements Serializable {
    @Serial
    private static final long serialVersionUID = -327792539979564131L;

    @ApiModelProperty("单据类型")
    private Integer billType;

    @ApiModelProperty("制单人id")
    private Long preparedBy;

    @ApiModelProperty("单据编号")
    private String billCode;

}
