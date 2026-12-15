package com.huake.erp.mail.config.proxy;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 域名匹配相关的配置。
 *
 * @author 杨海生
 * @since 2025年11月14日
 */
@Data
public class DomainConfig {
    private List<String> domains = new ArrayList<>();
}
