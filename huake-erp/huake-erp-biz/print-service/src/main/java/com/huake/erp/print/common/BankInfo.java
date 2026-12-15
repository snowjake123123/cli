package com.huake.erp.print.common;

import cn.hutool.core.text.CharSequenceUtil;

import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 收款银行信息（单据财务信息里选的银行账户）：打印时既有合在一起的「银行信息」，也有分开的各项（旧版模板常把账号、SWIFT 分开摆）
 *
 * @param accountName 账户名称
 * @param bankName    开户行
 * @param account     银行账号
 * @param swift       SWIFT 代码
 * @param address     银行地址
 * @author kian
 * @since 2026-11-09
 */
public record BankInfo(String accountName, String bankName, String account, String swift, String address) {

    /**
     * 合在一起的银行信息：账户名称、开户行、账号、SWIFT、银行地址各占一行，没填的不出现
     *
     * @return 文字；都没填时为空
     */
    public String text() {
        String s = Stream.of(accountName, bankName, account, CharSequenceUtil.isBlank(swift) ? null : "SWIFT: " + swift, address)
                .filter(CharSequenceUtil::isNotBlank).collect(Collectors.joining("\n"));
        return s.isEmpty() ? null : s;
    }
}
