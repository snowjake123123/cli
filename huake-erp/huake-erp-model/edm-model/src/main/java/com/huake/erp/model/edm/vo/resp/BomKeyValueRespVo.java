package com.huake.erp.model.edm.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author jiangzc
 * @since 2024-10-10
 */
@Getter
@Setter
public class BomKeyValueRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8975376162767157429L;

    private Long id;

    private Integer totalCount;
}
