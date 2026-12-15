package com.huake.erp.model.edm.vo;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * @author jiangzc
 * @since 2024-07-05
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmSignaturePageVo", description = "EdmSignaturePageVo 对象")
public class EdmOuterCustomerPageVo extends PageVO {

    @Serial
    private static final long serialVersionUID = 7481019631706787516L;

    @ApiModelProperty(value = "客群ID")
    private Long groupId;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

}
