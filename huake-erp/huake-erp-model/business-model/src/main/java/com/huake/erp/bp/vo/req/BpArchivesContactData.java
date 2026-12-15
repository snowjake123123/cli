package com.huake.erp.bp.vo.req;

import com.alibaba.excel.annotation.ExcelIgnore;
import com.alibaba.excel.annotation.ExcelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 供货商导入联系人信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-10-11
 */
@Getter
@Setter
@ToString
public class BpArchivesContactData implements Serializable {
    @Serial
    private static final long serialVersionUID = 1006133642582349830L;

    @ExcelIgnore
    private Long archivesId;

    @ExcelProperty(value = "档案编码", index = 0)
    private String archivesCode;

    @ExcelIgnore
    private Long contactId;

    @ExcelIgnore
    private String contactCode;

    @ExcelProperty(value = "联系人姓名", index = 1)
    private String contactName;

    /**
     * 联系人性别 0男1女2未知
     */
    @ExcelProperty(value = "性别", index = 2)
    private String sex;

    @ExcelProperty(value = "职务", index = 3)
    private String duty;

    @ExcelProperty(value = "座机", index = 4)
    private String telephone;

    @ExcelProperty(value = "联系电话", index = 5)
    private String phone;

    @ExcelProperty(value = "备用电话", index = 6)
    private String alternatePhone;

    @ExcelProperty(value = "邮箱", index = 7)
    private String commonMail;

    @ExcelProperty(value = "微信", index = 8)
    private String wechat;

    @ExcelProperty(value = "QQ", index = 9)
    private String qq;

    @ExcelProperty(value = "钉钉", index = 10)
    private String dingTalk;

}
