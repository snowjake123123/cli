package com.huake.erp.fms.service.customs;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CustomsXmlParserTest {

    @Test
    void parsesFeeTypesFromSampleNodeNames() {
        String xml = "<RtxMessage><Dec><DecHead>"
                + "<bgd_no>TEST-001</bgd_no><lj_date>20260802</lj_date>"
                + "<yf>147</yf><yf_type>3</yf_type><Yf_bz>USD</Yf_bz>"
                + "<bf>10</bf><Bf_type>4</Bf_type><Bf_bz>USD</Bf_bz>"
                + "<zf>5</zf><Zf_type>5</Zf_type><Zf_bz>USD</Zf_bz>"
                + "</DecHead><DecList><spxh>1</spxh></DecList></Dec></RtxMessage>";

        CustomsXmlDocument document = CustomsXmlParser.parse(xml.getBytes(StandardCharsets.UTF_8)).get(0);

        assertEquals("3", document.getFreight().getType());
        assertEquals("4", document.getInsurance().getType());
        assertEquals("5", document.getOtherFee().getType());
    }
}
