package com.huake.erp.mail.vo.box;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 邮箱账号数量概览
 *
 * @author xiaokang
 * @since 2024-04-10
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@AllArgsConstructor
@NoArgsConstructor
public class MailJunkSubjectVo {

    private String subject;

    private String fromAddress;

    private String sendTime;

}
