package com.huake.erp.bp.service;

import com.huake.erp.model.base.vo.DownListVo;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-08-21
 */
@FunctionalInterface
public interface IBpIdStrategy {

    DownListVo getBpId(Long moduleId);

}
