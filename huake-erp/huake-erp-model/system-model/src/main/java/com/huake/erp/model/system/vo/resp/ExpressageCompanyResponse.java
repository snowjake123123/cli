package com.huake.erp.model.system.vo.resp;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-05-13
 */

@Getter
@Setter
public class ExpressageCompanyResponse {

    private String returnCode;
    private String message;
    private boolean result;
    private String trackNumber;
    private List<ExpressCompany> expressCompanies;

    @Getter
    @Setter
    public static class ExpressCompany {
        private int lengthPre;
        private String comCode;
        private String name;
    }
}
