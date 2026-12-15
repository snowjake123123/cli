package com.huake.erp.crm.vo.req;

import com.huake.erp.crm.entity.CrmCustomerBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 客户基础信息查询
 *
 * @author heyangyang
 * @since 2022-12-01
 */

@EqualsAndHashCode(callSuper = true)
@Getter
@Setter
@ApiModel(value = "CrmCustomerBaseSelVo", description = "CrmCustomerBaseSelVo对象")
public class CrmCustomerBaseSelVo extends CrmCustomerBase implements Serializable {

    /**
     * 主键id的集合
     */
    @ApiModelProperty("主键id的集合")
    private List<Long> customerIds;

    /**
     * 组织id
     */
    @ApiModelProperty("组织Id")
    private Long orgId;

}
