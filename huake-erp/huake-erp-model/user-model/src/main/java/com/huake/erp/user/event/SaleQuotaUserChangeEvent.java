package com.huake.erp.user.event;

import com.huake.erp.user.vo.req.SaleQuotaUserChangeDTO;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 销售目标用户变更事件
 *
 * @author lwk
 * @since 2026-08-18
 */
@Getter
public class SaleQuotaUserChangeEvent extends ApplicationEvent {

    private final SaleQuotaUserChangeDTO dto;

    public SaleQuotaUserChangeEvent(Object source, SaleQuotaUserChangeDTO dto) {
        super(source);
        this.dto = dto;
    }
}
