package com.huake.erp.crm.service;

import com.huake.erp.common.util.ImportText;
import com.huake.erp.crm.vo.req.CrmCustomerContactSelfImportVo;
import com.huake.erp.crm.vo.req.CrmCustomerSelfImportVo;
import com.huake.erp.crm.vo.resp.CrmCustomerBaseImportVo;
import com.huake.erp.model.base.constants.ContactTypeCodeConstants;
import com.huake.erp.model.system.entity.ContactTypeFiledValue;
import com.huake.erp.model.system.vo.req.SysContactVo;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 客户导入：备注与公司简介追加、联系方式去重
 *
 * @author kian
 * @since 2026-11-12
 */
class CrmCustomerImportServiceTest {

    @Test
    void textAppendInsteadOfOverwrite() {
        assertEquals("原备注", ImportText.append("原备注", null, 1000));
        assertEquals("注册资本：100万元", ImportText.append(null, "注册资本：100万元", 1000));
        assertEquals("原备注\n注册资本：100万元", ImportText.append("原备注", "注册资本：100万元", 1000));
    }

    @Test
    void textNotAppendedTwice() {
        String once = ImportText.append("原备注", "注册资本：100万元", 1000);
        assertEquals(once, ImportText.append(once, "注册资本：100万元", 1000));
    }

    @Test
    void textTruncatedToLimitWithoutCuttingOriginal() {
        String longText = "甲".repeat(990);
        String result = ImportText.append(longText, "注册资本：100万元", 1000);
        assertEquals(longText + "\n注册资本：100万", result);
        assertEquals(1000, ImportText.append(null, "乙".repeat(1300), 1000).length());
        // 原内容已达上限（网页编辑可存 1028 字）时不追加，也不截断原内容
        String full = "丙".repeat(1028);
        assertEquals(full, ImportText.append(full, "注册资本：100万元", 1000));
    }

    @Test
    void enNameAppendedToCompanyProfile() {
        assertNull(CrmCustomerImportService.enNameProfile(" "));
        String profile = ImportText.append("原公司简介",
                CrmCustomerImportService.enNameProfile(" ABC Co., Ltd. "), 1000);
        assertEquals("原公司简介\n英文名：ABC Co., Ltd.", profile);
        assertEquals(profile, ImportText.append(profile,
                CrmCustomerImportService.enNameProfile("ABC Co., Ltd."), 1000));
    }

    @Test
    void nameMatchKeyIgnoresWidthAndCase() {
        assertEquals(ImportText.matchKey("TCL空调器(中山)有限公司"),
                ImportText.matchKey("TCL空调器（中山）有限公司"));
        assertEquals(ImportText.matchKey("abc科技有限公司"), ImportText.matchKey("ＡＢＣ科技有限公司"));
    }

    @Test
    void importNameAlignedToExistingCustomer() {
        Map<String, List<List<CrmCustomerSelfImportVo>>> dataMap = new LinkedHashMap<>();
        dataMap.put("TCL空调器（中山）有限公司", rows("TCL空调器（中山）有限公司", 4));
        dataMap.put("新公司（西安）有限公司", rows("新公司（西安）有限公司", 5));
        dataMap.put("新公司(西安)有限公司", rows("新公司(西安)有限公司", 6));
        dataMap.put("已有公司有限公司", rows("已有公司有限公司", 7));
        CrmCustomerBaseImportVo tcl = new CrmCustomerBaseImportVo();
        tcl.setCustomerName("TCL空调器(中山)有限公司");
        CrmCustomerBaseImportVo exact = new CrmCustomerBaseImportVo();
        exact.setCustomerName("已有公司有限公司");
        Map<String, List<List<CrmCustomerSelfImportVo>>> result = CrmCustomerImportService.alignCustomerNames(dataMap, List.of(tcl, exact));
        assertEquals(List.of("TCL空调器(中山)有限公司", "新公司（西安）有限公司", "已有公司有限公司"), new ArrayList<>(result.keySet()));
        assertEquals("TCL空调器(中山)有限公司", result.get("TCL空调器(中山)有限公司").get(0).get(0).getCustomerName());
        // 文件里同一客户的两种写法合并成一个客户，按第一次出现的写法新建
        List<List<CrmCustomerSelfImportVo>> merged = result.get("新公司（西安）有限公司");
        assertEquals(2, merged.size());
        assertEquals("新公司（西安）有限公司", merged.get(1).get(0).getCustomerName());
    }

    private static List<List<CrmCustomerSelfImportVo>> rows(String name, int rowIndex) {
        CrmCustomerSelfImportVo row = new CrmCustomerSelfImportVo();
        row.setCustomerName(name);
        row.setRowIndex(rowIndex);
        List<List<CrmCustomerSelfImportVo>> groups = new ArrayList<>();
        groups.add(new ArrayList<>(List.of(row)));
        return groups;
    }

    @Test
    void contactWaysExistingInCustomerAreSkipped() {
        CrmCustomerSelfImportVo row = row(
                contact("13800000001", null, "new@qq.com", null),
                contact("138-0000-0002", "020-12345678", "OLD@QQ.COM", null),
                contact(null, null, null, null));
        CrmCustomerImportService.ContactWaySeen seen = new CrmCustomerImportService.ContactWaySeen(dbCustomer());

        CrmCustomerImportService.dealRepeatContactWay(row, seen);

        // 手机已存在被去掉，邮箱是新的，联系人保留
        // 联系方式全部已存在（号码格式不同、邮箱大小写不同），整条不新增
        // 只有姓名、没有联系方式的联系人照旧保留
        assertEquals(2, row.getContactImportVos().size());
        CrmCustomerContactSelfImportVo kept = row.getContactImportVos().get(0);
        assertNull(kept.getCellphone());
        assertEquals("new@qq.com", kept.getCommonMail());
    }

    @Test
    void contactWaysRepeatedInLaterRowsAreSkipped() {
        CrmCustomerImportService.ContactWaySeen seen = new CrmCustomerImportService.ContactWaySeen(null);
        CrmCustomerSelfImportVo first = row(contact("13900000001", "0755-1111", "a@qq.com", "b@qq.com"));
        CrmCustomerSelfImportVo second = row(contact("139 0000 0001", "0755-2222", "B@qq.com", null));

        CrmCustomerImportService.dealRepeatContactWay(first, seen);
        CrmCustomerImportService.dealRepeatContactWay(second, seen);

        assertEquals(1, first.getContactImportVos().size());
        CrmCustomerContactSelfImportVo secondContact = second.getContactImportVos().get(0);
        assertNull(secondContact.getCellphone());
        assertNull(secondContact.getCommonMail());
        assertEquals("0755-2222", secondContact.getPhone());
    }

    private static CrmCustomerBaseImportVo dbCustomer() {
        SysContactVo contact = new SysContactVo();
        contact.setCommonMail("old@qq.com");
        ContactTypeFiledValue phone = new ContactTypeFiledValue();
        phone.setContactTypeCode(ContactTypeCodeConstants.PHONE);
        phone.setValue("13800000001");
        ContactTypeFiledValue landline = new ContactTypeFiledValue();
        landline.setContactTypeCode(ContactTypeCodeConstants.LANDLINE_PHONE);
        landline.setValue("(020)12345678");
        ContactTypeFiledValue other = new ContactTypeFiledValue();
        other.setContactTypeCode("wechat");
        other.setValue("13800000002");
        contact.setContactTypeList(new ArrayList<>(List.of(phone, landline, other)));
        SysContactVo secondContact = new SysContactVo();
        ContactTypeFiledValue mobile = new ContactTypeFiledValue();
        mobile.setContactTypeCode(ContactTypeCodeConstants.PHONE);
        mobile.setValue("+13800000002");
        secondContact.setContactTypeList(new ArrayList<>(List.of(mobile)));
        CrmCustomerBaseImportVo customer = new CrmCustomerBaseImportVo();
        customer.setSysContactList(List.of(contact, secondContact));
        return customer;
    }

    private static CrmCustomerSelfImportVo row(CrmCustomerContactSelfImportVo... contacts) {
        CrmCustomerSelfImportVo row = new CrmCustomerSelfImportVo();
        row.setContactName("企查查联系人1");
        row.setContactImportVos(new ArrayList<>(List.of(contacts)));
        return row;
    }

    private static CrmCustomerContactSelfImportVo contact(String cellphone, String phone, String commonMail, String alternativeMail) {
        CrmCustomerContactSelfImportVo contact = new CrmCustomerContactSelfImportVo();
        contact.setContactName("企查查联系人");
        contact.setCellphone(cellphone);
        contact.setPhone(phone);
        contact.setCommonMail(commonMail);
        contact.setAlternativeMail(alternativeMail);
        return contact;
    }
}
