package com.huake.erp.common.vo;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** 组织字段只在服务端授权时使用。 */
class BusinessTipArchiveRespVoTest {
    @Test
    void omitsInternalOrganizationFromAddressTips() {
        BusinessTipArchiveRespVo archive = new BusinessTipArchiveRespVo();
        archive.setOrgId(5L);
        ObjectMapper json = new ObjectMapper();
        assertFalse(json.valueToTree(archive).has("orgId"));
    }
}
