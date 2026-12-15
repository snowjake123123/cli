package com.huake.erp.system.api.dto;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * WMS 库存流水制单人候选的轻量用户信息。
 *
 * @author 杨海生
 * @since 2026-08-06
 */
@Getter
@Setter
public class WmsUserCandidateDto implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;
    private String realName;
}
