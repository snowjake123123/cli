package com.huake.erp.model.edm.vo;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmInnerCustomerPageVo", description = "邮件营销内部客户分页返回对象")
public class EdmInnerCustomerPageVo extends PageVO {
    /**
     * 客群ID
     */
    @ApiModelProperty(value = "客群ID")
    private Long groupId;
}
