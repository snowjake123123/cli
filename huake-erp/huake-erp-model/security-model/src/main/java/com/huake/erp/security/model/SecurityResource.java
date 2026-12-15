package com.huake.erp.security.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 自定义资源类
 *
 * @author Liuzy
 * @since 2022-11-15
 */
@Data
public class SecurityResource implements Serializable {
    String action;
    String permission;
}
