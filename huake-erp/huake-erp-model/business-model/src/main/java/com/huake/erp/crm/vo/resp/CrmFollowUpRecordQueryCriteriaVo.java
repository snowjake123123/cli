package com.huake.erp.crm.vo.resp;

import com.huake.erp.model.system.vo.req.SysContactVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 跟进记录查询条件返回值
 *
 * @author heyangyang
 * @since 2023-04-12
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CrmFollowUpRecordQueryCriteriaVo", description = "CrmFollowUpRecordQueryCriteriaVo")
public class CrmFollowUpRecordQueryCriteriaVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1236729643411319010L;
    /**
     * 客户分管人
     */
    @ApiModelProperty("客户分管人信息")
    private List<CrmChargeUserVo> chargeUsers;

    /**
     * 客户联系人
     */
    @ApiModelProperty("客户联系人")
    private List<SysContactVo> contacts;

}

