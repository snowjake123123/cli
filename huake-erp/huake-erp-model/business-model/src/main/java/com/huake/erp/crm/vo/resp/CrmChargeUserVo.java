package com.huake.erp.crm.vo.resp;

import com.huake.erp.crm.entity.CrmChargeUser;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 客户联系人信息
 *
 * @author heyangyang
 * @since 2022-12-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@ApiModel(value = "CrmChargeUserVo", description = "客户联系人返回信息")
public class CrmChargeUserVo extends CrmChargeUser implements Serializable {

    @Serial
    private static final long serialVersionUID = 4945580224581238234L;

    /**
     * 用户真实姓名
     */
    @ApiModelProperty("用户真实姓名")
    private String realName;

    /**
     * 工号
     */
    @ApiModelProperty("工号")
    private String userNo;

}
