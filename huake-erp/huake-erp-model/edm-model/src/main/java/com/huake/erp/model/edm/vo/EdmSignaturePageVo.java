package com.huake.erp.model.edm.vo;

import com.huake.erp.model.base.vo.PageVO;
import io.swagger.annotations.ApiModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "EdmSignaturePageVo", description = "EdmSignaturePageVo 对象")
public class EdmSignaturePageVo extends PageVO {
}
