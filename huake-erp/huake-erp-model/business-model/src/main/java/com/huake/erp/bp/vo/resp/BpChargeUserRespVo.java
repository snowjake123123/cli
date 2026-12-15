package com.huake.erp.bp.vo.resp;

import com.huake.erp.bp.entity.BpChargeUser;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 供货商分管人扩展实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-02-02
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货商分管人扩展实体类")
public class BpChargeUserRespVo extends BpChargeUser {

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
