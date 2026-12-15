package com.huake.erp.model.edm.vo.umail.req;

import com.alibaba.excel.annotation.ExcelProperty;
import com.huake.erp.business.vo.req.RowIndex;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 邮件营销客群联系人导入 VO
 *
 * @author lwk
 * @since 2026-03-19
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class EdmUmailCustomerImportVo extends RowIndex implements Serializable {

    @Serial
    private static final long serialVersionUID = 9069147265594597784L;

    @ExcelProperty(value = "邮箱地址*", index = 0)
    private String email;

    @ExcelProperty(value = "姓名", index = 1)
    private String name;

    @ExcelProperty(value = "性别", index = 2)
    private String sex;

    @ExcelProperty(value = "职务", index = 3)
    private String duty;

    @ExcelProperty(value = "国家", index = 4)
    private String country;

    @Override
    public String toString() {
        return "email=" + email.trim() + ", name=" + name.trim() + ", sex=" + sex.trim() + ", duty=" + duty.trim() + ", country=" + country.trim();
    }
}
