package com.huake.erp.crm.vo.req;

import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

@Getter
@Setter
@ApiModel(value = "CrmClueContactRecordReqVo", description = "客户线索联系人记录查询列表入参实体类")
public class CrmClueContactRecordReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1566457410510361968L;
    /**
     * 客户id
     */
    @ApiModelProperty(value = "客户id")
    private Long customerId;


    /**
     * 联系人id
     */
    @ApiModelProperty(value = "联系人id")
    @TableField("contact_id")
    private Long contactId;
}
