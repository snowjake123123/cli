package com.huake.erp.fms.service.customs;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CustomsXmlValidatorTest {

    @Test
    void rejectsEmptyDocument() {
        assertThrows(RuntimeException.class, () -> CustomsXmlValidator.validate(Collections.emptyList()));
    }

    @Test
    void rejectsMalformedXml() {
        assertThrows(RuntimeException.class,
                () -> CustomsXmlParser.parse("<RtxMessage>".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void rejectsMissingRequiredContent() {
        String xml = validXml().replace("<cj_type>FOB</cj_type>", "<cj_type></cj_type>")
                .replace("<cmcode>HS</cmcode>", "<cmcode></cmcode>");
        assertThrows(RuntimeException.class, () -> CustomsXmlValidator.validate(
                CustomsXmlParser.parse(xml.getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void rejectsMissingItems() {
        String xml = validXml().replace("<DecList><spxh>1</spxh><cmcode>HS</cmcode><cm_name>Item</cm_name>"
                + "<Yb_bz>USD</Yb_bz><yb_amt>1</yb_amt><Fd_unit>001</Fd_unit><Fd_qnt>1</Fd_qnt>"
                + "<Cj_unit>001</Cj_unit><Cj_qnt>1</Cj_qnt></DecList>", "");
        assertThrows(RuntimeException.class, () -> CustomsXmlValidator.validate(
                CustomsXmlParser.parse(xml.getBytes(StandardCharsets.UTF_8))));
    }

    @Test
    void acceptsExpectedRequiredFields() {
        String xml = validXml();
        assertDoesNotThrow(() -> CustomsXmlValidator.validate(
                CustomsXmlParser.parse(xml.getBytes(StandardCharsets.UTF_8))));
    }

    private static String validXml() {
        return "<RtxMessage><Dec><DecHead>"
                + "<bgd_no>TEST-001</bgd_no><lj_date>20260802</lj_date><cj_type>FOB</cj_type>"
                + "</DecHead><DecList><spxh>1</spxh><cmcode>HS</cmcode><cm_name>Item</cm_name>"
                + "<Yb_bz>USD</Yb_bz><yb_amt>1</yb_amt><Fd_unit>001</Fd_unit><Fd_qnt>1</Fd_qnt>"
                + "<Cj_unit>001</Cj_unit><Cj_qnt>1</Cj_qnt></DecList></Dec></RtxMessage>";
    }
}
