package com.huake.erp.product.vo.resp;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * @author huixiao.song
 * @date 2024-10-15
 * @desc
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PdInfoSpuBrandVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 8766192503049794103L;

    /**
     * 产品ID
     */
    private Long pdId;

    /**
     * 品牌ID
     */
    private Long brandId;

    /**
     * 品牌中文名称
     */
    private String brandNameCn;

    /**
     * 品牌英文名称
     */
    private String brandNameEn;
}
