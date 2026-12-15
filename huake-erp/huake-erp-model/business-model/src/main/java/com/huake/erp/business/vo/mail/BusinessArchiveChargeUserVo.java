package com.huake.erp.business.vo.mail;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 业务方分管人扩展实体类
 *
 * @author xiaokang
 * @since 2024-04-28
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor
@ApiModel("业务方分管人扩展实体类")
public class BusinessArchiveChargeUserVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 562464012911214282L;

    /**
     * 分管人id
     */
    @ApiModelProperty("分管人id")
    private Long chargeUserId;

    /**
     * 分管人姓名
     */
    @ApiModelProperty("分管人姓名")
    private String chargeUserName;

}
