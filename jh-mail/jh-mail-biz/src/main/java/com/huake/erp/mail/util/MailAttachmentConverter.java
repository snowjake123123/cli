package com.huake.erp.mail.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.lang.Tuple;
import com.google.common.collect.Lists;
import com.huake.erp.file.api.dto.MailAttachmentDto;
import lombok.extern.slf4j.Slf4j;

import javax.mail.util.ByteArrayDataSource;
import java.util.Base64;
import java.util.List;

/**
 * 邮件附件转换工具类
 *
 * @author 杨海生
 * @since 2025-8-7
 */
@Slf4j
public final class MailAttachmentConverter {

    private MailAttachmentConverter() {
    }

    /**
     * 转换Tuple列表为MailAttachmentDto列表
     *
     * @param tuples Tuple列表
     * @return MailAttachmentDto列表
     */
    public static List<MailAttachmentDto> convertTuplesToDto(List<Tuple> tuples) {
        if (CollUtil.isEmpty(tuples)) {
            return Lists.newArrayList();
        }

        List<MailAttachmentDto> dtoList = Lists.newArrayList();

        for (Tuple tuple : tuples) {
            try {
                ByteArrayDataSource dataSource = tuple.get(0);
                Long mailId = tuple.get(1);
                Integer objType = tuple.get(2);
                String fileName = tuple.get(3);
                String md5Code = tuple.get(4);

                if (dataSource == null) {
                    log.warn("跳过空的ByteArrayDataSource，邮件ID: {}", mailId);
                    continue;
                }

                // 将ByteArrayDataSource的内容转换为Base64编码的字符串
                byte[] fileBytes;
                try (var inputStream = dataSource.getInputStream()) {
                    fileBytes = inputStream.readAllBytes();
                }

                String base64Content = Base64.getEncoder().encodeToString(fileBytes);

                MailAttachmentDto dto = MailAttachmentDto.builder()
                        .fileContent(base64Content)
                        .mailId(mailId)
                        .objType(objType)
                        .fileName(fileName)
                        .md5Code(md5Code)
                        .contentType(dataSource.getContentType())
                        .build();

                dtoList.add(dto);

            } catch (Exception e) {
                log.error("转换Tuple为MailAttachmentDto失败: {}", e.getMessage(), e);
            }
        }

        return dtoList;
    }
}
