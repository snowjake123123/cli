package com.huake.erp.print.common;

import com.huake.erp.print.schema.FieldType;
import com.huake.erp.print.schema.PrintField;

/**
 * 公司（单据所属组织，取自「公司管理」）
 *
 * @param name      公司名称
 * @param nameEn    公司英文名称（没填时同中文）
 * @param address   地址
 * @param addressEn 英文地址（没填时同中文）
 * @param phone     电话
 * @param fax       传真
 * @param email     邮箱
 * @param website   网站
 * @param logo      Logo 图片地址
 * @param bank      收款银行信息（单据上选的收款账户，多行文字）
 * @param bankAccountName 银行账户名称
 * @param bankName    开户行
 * @param bankAccount 银行账号
 * @param bankSwift   SWIFT 代码
 * @param bankAddress 银行地址
 * @author kian
 * @since 2026-11-02
 */
public record CompanyPart(
        @PrintField(name = "公司名称", nameEn = "Company", en = true) String name,
        String nameEn,
        @PrintField(name = "公司地址", nameEn = "Address", en = true) String address,
        String addressEn,
        @PrintField(name = "公司电话", nameEn = "Tel") String phone,
        @PrintField(name = "公司传真", nameEn = "Fax") String fax,
        @PrintField(name = "公司邮箱", nameEn = "Email") String email,
        @PrintField(name = "公司网站", nameEn = "Website") String website,
        @PrintField(name = "公司 Logo", nameEn = "Logo", type = FieldType.IMAGE) String logo,
        @PrintField(name = "银行信息", nameEn = "Bank") String bank,
        @PrintField(name = "银行账户名称", nameEn = "Account Name") String bankAccountName,
        @PrintField(name = "开户行", nameEn = "Bank Name") String bankName,
        @PrintField(name = "银行账号", nameEn = "Account No.") String bankAccount,
        @PrintField(name = "SWIFT 代码", nameEn = "SWIFT") String bankSwift,
        @PrintField(name = "银行地址", nameEn = "Bank Address") String bankAddress) {
}
