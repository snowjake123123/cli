package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.entity.CrmChargeUser;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collection;
import java.util.List;

/**
 * 客户分管人信息查询
 *
 * @author heyangyang
 * @since 2022-11-30
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class CrmChargeUserSelVo extends CrmChargeUser implements Serializable {

    @Serial
    private static final long serialVersionUID = 4930992290528187873L;

    /**
     * 客户id集合
     */
    @ApiModelProperty("客户id集合")
    private Collection<Long> customerIds;


    /**
     * 分管人id集合
     */
    @ApiModelProperty("客户id集合")
    private List<Long> userIds;


}
