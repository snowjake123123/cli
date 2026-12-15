package com.huake.erp.model.base.i18n;

import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 请求参数
 *
 * @author heyangyang
 * @since 2025-09-25
 */

@Getter
@Setter
public class I18nParam implements Serializable {

    private String key;

    private List<I18nField> fieldList;

}
