package com.huake.erp.model.system.vo.req;

import com.huake.erp.model.base.vo.PageVO;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

@Data
@EqualsAndHashCode(callSuper = true)
public class SysCommonSelVo extends PageVO {
    @Serial
    private static final long serialVersionUID = -7625430328526538149L;

    private Long id;

}
