package com.huake.erp.crm.vo.resp;

import com.huake.erp.crm.entity.CrmCustomerBase;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * chat查询客户档案返回数据
 *
 * @author heyangyang
 * @since 2025-12-02
 */

@Getter
@Setter
public class CrmChatPageRespVo extends CrmCustomerBase implements Serializable {

    @ApiModelProperty("国家名称")
    private String countryName;

    @ApiModelProperty("分管人用户集合")
    private List<CrmChargeUserVo> chargeUsers;

    @ApiModelProperty("所属团队")
    private String teamName;

    @ApiModelProperty("relationStatus类型：0:主关联 1 普通关联 2 无关联")
    private Integer relationStatus;

    private List<Long> deptIds;

}
