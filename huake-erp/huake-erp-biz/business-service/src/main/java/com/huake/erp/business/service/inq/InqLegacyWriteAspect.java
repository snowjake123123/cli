package com.huake.erp.business.service.inq;

import com.huake.erp.business.service.inq.annotation.InqAggregateWrite;
import com.huake.erp.business.service.inq.model.InqLegacyWriteScope;
import com.huake.erp.business.vo.req.inq.EditPartialVo;
import com.huake.erp.business.vo.resp.BizGenerateInquiryQuotationVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.InqErrorCode;
import com.huake.erp.model.system.vo.req.BizFileReq;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Array;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * 仅接管显式登记的询价旧业务入口，事务委托独立代理 Bean，避免内层隔离级别失效。
 *
 * @author kimi0614
 * @since 2026-10-22
 */
@Slf4j
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
@RequiredArgsConstructor
public class InqLegacyWriteAspect {

    private final InqLegacyWriteTransactionService transactionService;
    private final ExpressionParser parser = new SpelExpressionParser();

    /**
     * 解析编译期声明的所属表达式，先进入最外层 RC 事务再执行原业务。
     *
     * @param invocation 原业务调用
     * @param write      询价入口声明
     * @return 原业务响应
     * @throws Throwable 原业务异常，整笔事务回滚
     */
    @Around("@annotation(write)")
    public Object execute(ProceedingJoinPoint invocation, InqAggregateWrite write) throws Throwable {
        StandardEvaluationContext expressions = new StandardEvaluationContext();
        Object[] arguments = invocation.getArgs();
        requirePartialFields(invocation.getSignature().getName(), arguments);
        for (int index = 0; index < arguments.length; index++) {
            expressions.setVariable("p" + index, arguments[index]);
        }
        InqLegacyWriteScope scope = new InqLegacyWriteScope();
        add(scope.getPurchaseIds(), value(write.purchase(), expressions));
        add(scope.getSaleIds(), value(write.sales(), expressions));
        add(scope.getProductIds(), value(write.products(), expressions));
        add(scope.getRecommendationIds(), value(write.recommendations(), expressions));
        add(scope.getQuotationIds(), value(write.quotations(), expressions));
        add(scope.getDemandIds(), value(write.demands(), expressions));
        scope.setBillType(write.billType().getValue());
        Object bills = value(write.bills(), expressions);
        if (bills instanceof Collection<?> values) {
            values.stream().filter(item -> item != null && Long.parseLong(item.toString()) > 0)
                    .forEach(item -> add(scope.getBillIds(), item));
        } else if (bills != null && Long.parseLong(bills.toString()) > 0) {
            add(scope.getBillIds(), bills);
        }
        Object adoptions = value(write.adoptions(), expressions);
        if (adoptions != null) {
            scope.setAdoptions(((Collection<?>) adoptions).stream().map(BizGenerateInquiryQuotationVo.class::cast).toList());
            for (BizGenerateInquiryQuotationVo adoption : scope.getAdoptions()) {
                if (adoption == null || adoption.getId() == null || adoption.getInquiryId() == null
                        || !scope.getQuotationIds().add(adoption.getId())) {
                    throw new ServiceException(InqErrorCode.E92100);
                }
                add(scope.getSaleIds(), adoption.getInquiryId());
            }
        }
        Object files = value(write.files(), expressions);
        if (files != null) {
            scope.setFiles(((Collection<?>) files).stream().map(BizFileReq.class::cast).toList());
        }
        return transactionService.execute(scope, write, invocation);
    }

    private void requirePartialFields(String method, Object[] arguments) {
        if (arguments.length == 0 || !(arguments[0] instanceof EditPartialVo request)) {
            return;
        }
        Set<String> allowed = switch (method) {
            case "editQuotationField" ->
                    new HashSet<>(Set.of("supplierId", "supplierCode", "supplierName", "skuPdId", "skuPdCode",
                            "pdNumber", "meterUnitName", "saleGuidancePrice", "purchaseGuidancePrice", "grossMargin", "quotationValidity",
                            "deliveryCycle", "factoryProductNo", "purchaseRemark"));
            case "editInquiryProductField", "editRecommendProductField", "editProduct" -> new HashSet<>(Set.of(
                    "pdId", "pdCode", "pdCnName", "pdCnModel", "specsCnName", "meterUnitName", "meterUnitEnName", "meterUnitSymbol", "saleRemark"));
            case "editProductCount" -> Set.of("count");
            case "editProductQuote" -> Set.of("unitPrice");
            case "editCurrency" -> Set.of("currencyId", "currencyName");
            case "editQuotationValidity" -> Set.of("quotationValidity");
            case "editBase" ->
                    Set.of("sheetTime", "quotationValidity", "customerId", "originalCustomerId", "customerCode", "customerName",
                            "dealStatus", "countryId", "countryName", "settlementMethodId", "abbreviation", "settlementMethodCnName",
                            "currencyId", "currencyName", "deliveryDateType", "deliveryDate", "deliveryDay");
            default -> Set.of();
        };
        if (request.getId() == null && method.equals("editQuotationField")) {
            allowed.addAll(Set.of("inquiryId", "pdInfoId", "spuPdType"));
        }
        if (request.getFieldMap() == null || request.getFieldMap().isEmpty() || !allowed.containsAll(request.getFieldMap().keySet())) {
            throw new ServiceException(InqErrorCode.E92100);
        }
    }

    private Object value(String expression, StandardEvaluationContext expressions) {
        return expression.isEmpty() ? null : parser.parseExpression(expression).getValue(expressions);
    }

    private void add(Set<Long> ids, Object value) {
        if (value == null) {
            return;
        }
        if (value instanceof Collection<?> values) {
            values.forEach(item -> add(ids, item));
        } else if (value.getClass().isArray()) {
            for (int index = 0; index < Array.getLength(value); index++) {
                add(ids, Array.get(value, index));
            }
        } else {
            Long id;
            try {
                id = Long.valueOf(value.toString());
            } catch (NumberFormatException exception) {
                throw new ServiceException(InqErrorCode.E92100);
            }
            if (id <= 0) {
                throw new ServiceException(InqErrorCode.E92100);
            }
            ids.add(id);
        }
    }
}
