package com.huake.erp.mail.vo;


import lombok.Data;
import lombok.experimental.Accessors;

import java.util.Map;

/**
 * @author xiaokang
 * @since 2023-08-16
 */
@Data
@Accessors(chain = true)
public class MailContentVo {

    private StringBuilder content = new StringBuilder();

    private boolean containPlain;


    public String getContent(Map<String, String> innerImg) {
        String finalContent = content.toString();
        for (Map.Entry<String, String> entry : innerImg.entrySet()) {
            String replacedText = "cid:" + entry.getKey();
            finalContent = finalContent.replace(replacedText, entry.getValue());
        }
        return finalContent;
    }
}

