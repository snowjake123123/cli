package com.huake.erp.fms.service.customs;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.FmsErrorCode;

import java.util.List;

/**
 * 关税单XML文档校验器
 */
final class CustomsXmlValidator {

    private CustomsXmlValidator() {
    }

    static void validate(List<CustomsXmlDocument> documents) {
        if (documents == null || documents.isEmpty()) {
            throw invalidContent();
        }
        for (CustomsXmlDocument document : documents) {
            if (document == null || document.getParseError() != null
                    || isBlank(document.getCustomsNo()) || document.getExportDate() == null
                    || isBlank(document.getTradeType()) || document.getItems() == null
                    || document.getItems().isEmpty()) {
                throw invalidContent();
            }
            for (CustomsXmlDocument.Item item : document.getItems()) {
                if (item == null || isBlank(item.getItemNo()) || isBlank(item.getHsCode())
                        || isBlank(item.getProductName()) || isBlank(item.getCurrency())
                        || item.getAmount() == null || item.getDeclaredQuantity() == null
                        || isBlank(item.getDeclaredUnit()) || item.getFirstQuantity() == null
                        || isBlank(item.getFirstUnit())) {
                    throw invalidContent();
                }
            }
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static ServiceException invalidContent() {
        return new ServiceException(FmsErrorCode.E70824);
    }
}
