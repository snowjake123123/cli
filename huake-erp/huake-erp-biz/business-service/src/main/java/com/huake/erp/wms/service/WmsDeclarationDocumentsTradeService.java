package com.huake.erp.wms.service;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsTradeMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsTrade;
import com.huake.erp.wms.vo.resp.declaration.WmsDeclarationDocumentsTradeResp;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * @author jiangzc
 * @since 2024-12-23
 */
@Service
public class WmsDeclarationDocumentsTradeService extends ServiceImpl<WmsDeclarationDocumentsTradeMapper,
        WmsDeclarationDocumentsTrade> {
    public WmsDeclarationDocumentsTrade getTradeByDocumentId(Long documentId) {
        List<WmsDeclarationDocumentsTrade> trades = baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsTrade>()
                .eq(WmsDeclarationDocumentsTrade::getDocumentId, documentId));
        return Optional.ofNullable(trades)
                .filter(lst -> !lst.isEmpty())
                .map(lst -> lst.get(0))
                .orElse(null);
    }

    public List<WmsDeclarationDocumentsTrade> getTradeByDocumentIds(List<Long> documentIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<WmsDeclarationDocumentsTrade>()
                .in(WmsDeclarationDocumentsTrade::getDocumentId, documentIds));
    }

    @NotNull
    public WmsDeclarationDocumentsTradeResp buildMergedTradeResultByDocumentIds(List<Long> documentIds) {
        List<WmsDeclarationDocumentsTrade> trades = getTradeByDocumentIds(documentIds);
        WmsDeclarationDocumentsTradeResp tradeResult = new WmsDeclarationDocumentsTradeResp();
        // 订单条款
        choiceClause(trades, tradeResult);

        // 贸易术语
        setIfAllEqualForTrade(tradeResult::setTradeTerm, trades, WmsDeclarationDocumentsTrade::getTradeTerm, Objects::nonNull);

        // 贸易方式
        setIfAllEqualForTrade(tradeResult::setFormCommerce, trades, WmsDeclarationDocumentsTrade::getFormCommerce, Objects::nonNull);

        // 贸易性质
        setIfAllEqualForTrade(tradeResult::setNatureTrade, trades, WmsDeclarationDocumentsTrade::getNatureTrade, Objects::nonNull);

        //运输方式
        choiceTransport(trades, tradeResult);

        // 原产国家
        choiceOriginCountry(trades, tradeResult);

        // 原产地
        setIfAllEqualForTrade(tradeResult::setOriginPlace, trades, WmsDeclarationDocumentsTrade::getOriginPlace, StrUtil::isNotBlank);

        // 境内货源地
        setIfAllEqualForTrade(tradeResult::setGoodsSource, trades, WmsDeclarationDocumentsTrade::getGoodsSource, StrUtil::isNotBlank);

        // 出运国家
        choiceShipmentCountry(trades, tradeResult);

        // 装运港口
        choiceShipmentPort(trades, tradeResult);

        // 目的国家
        choiceDestinationCountry(trades, tradeResult);

        // 目的港口
        choiceDestinationPort(trades, tradeResult);

        // 保费
        setIfAllEqualForComparable(tradeResult::setPremium, trades, WmsDeclarationDocumentsTrade::getPremium);

        // 运费
        setIfAllEqualForComparable(tradeResult::setFreight, trades, WmsDeclarationDocumentsTrade::getFreight);

        // 杂费
        setIfAllEqualForComparable(tradeResult::setIncidentals, trades, WmsDeclarationDocumentsTrade::getIncidentals);

        // 交货日期
        setIfAllEqualForTrade(tradeResult::setDeliveryDate, trades, WmsDeclarationDocumentsTrade::getDeliveryDate, Objects::nonNull);

        // 信用证号
        setIfAllEqualForTrade(tradeResult::setCreditCode, trades, WmsDeclarationDocumentsTrade::getCreditCode, StrUtil::isNotBlank);

        // 信用证日期
        setIfAllEqualForTrade(tradeResult::setCreditDate, trades, WmsDeclarationDocumentsTrade::getCreditDate, Objects::nonNull);
        return tradeResult;
    }

    private void choiceClause(List<WmsDeclarationDocumentsTrade> trades, WmsDeclarationDocumentsTradeResp tradeResult) {
        List<Long> clauseIds = trades.stream().map(WmsDeclarationDocumentsTrade::getClauseId).filter(ObjectUtil::isNotNull).distinct().toList();
        if (clauseIds.size() != 1) {
            tradeResult.setClauseId(null);
            tradeResult.setClauseName(null);
        } else {
            Optional<WmsDeclarationDocumentsTrade> firstTrade = trades.stream()
                    .filter(trade -> Objects.nonNull(trade.getClauseId()))
                    .findFirst();
            if (firstTrade.isPresent()) {
                tradeResult.setClauseId(firstTrade.get().getClauseId());
                tradeResult.setClauseName(firstTrade.get().getClauseName());
            } else {
                tradeResult.setClauseId(null);
                tradeResult.setClauseName(null);
            }
        }
    }

    private void choiceTransport(List<WmsDeclarationDocumentsTrade> trades, WmsDeclarationDocumentsTradeResp tradeResult) {
        List<Long> transportIds = trades.stream().map(WmsDeclarationDocumentsTrade::getTransportId).filter(ObjectUtil::isNotNull).distinct().toList();
        if (transportIds.size() != 1) {
            tradeResult.setTransportId(null);
            tradeResult.setTransportName(null);
        } else {
            Optional<WmsDeclarationDocumentsTrade> firstTrade = trades.stream()
                    .filter(trade -> Objects.nonNull(trade.getTransportId()))
                    .findFirst();
            if (firstTrade.isPresent()) {
                tradeResult.setTransportId(firstTrade.get().getTransportId());
                tradeResult.setTransportName(firstTrade.get().getTransportName());
            } else {
                tradeResult.setTransportId(null);
                tradeResult.setTransportName(null);
            }
        }
    }

    private void choiceOriginCountry(List<WmsDeclarationDocumentsTrade> trades, WmsDeclarationDocumentsTradeResp tradeResult) {
        List<Long> originCountries = trades.stream().map(WmsDeclarationDocumentsTrade::getOriginCountryId).filter(ObjectUtil::isNotNull).distinct().toList();
        if (originCountries.size() != 1) {
            tradeResult.setOriginCountryId(null);
            tradeResult.setOriginCountry(null);
        } else {
            Optional<WmsDeclarationDocumentsTrade> firstTrade = trades.stream()
                    .filter(trade -> Objects.nonNull(trade.getOriginCountryId()))
                    .findFirst();
            if (firstTrade.isPresent()) {
                tradeResult.setOriginCountryId(firstTrade.get().getOriginCountryId());
                tradeResult.setOriginCountry(firstTrade.get().getOriginCountry());
            } else {
                tradeResult.setOriginCountryId(null);
                tradeResult.setOriginCountry(null);
            }

        }
    }

    private void choiceShipmentCountry(List<WmsDeclarationDocumentsTrade> trades, WmsDeclarationDocumentsTradeResp tradeResult) {
        List<Long> shipmentCountryIds = trades.stream().map(WmsDeclarationDocumentsTrade::getShipmentCountryId).filter(ObjectUtil::isNotNull).distinct().toList();
        if (shipmentCountryIds.isEmpty()) {
            setIfAllEqualForTrade(tradeResult::setShipmentCountry, trades, WmsDeclarationDocumentsTrade::getShipmentCountry, StrUtil::isNotBlank);
        } else if (shipmentCountryIds.size() > 1) {
            tradeResult.setShipmentCountryId(null);
            tradeResult.setShipmentCountry(null);
        } else {
            Optional<WmsDeclarationDocumentsTrade> firstTrade = trades.stream()
                    .filter(trade -> Objects.nonNull(trade.getShipmentCountryId()))
                    .findFirst();
            if (firstTrade.isPresent()) {
                tradeResult.setShipmentCountryId(firstTrade.get().getShipmentCountryId());
                tradeResult.setShipmentCountry(firstTrade.get().getShipmentCountry());
            } else {
                tradeResult.setShipmentCountryId(null);
                tradeResult.setShipmentCountry(null);
            }
        }


    }

    private void choiceShipmentPort(List<WmsDeclarationDocumentsTrade> trades, WmsDeclarationDocumentsTradeResp tradeResult) {
        List<Long> shipmentPortIds = trades.stream().map(WmsDeclarationDocumentsTrade::getShipmentPortId).filter(ObjectUtil::isNotNull).distinct().toList();
        if (shipmentPortIds.size() != 1) {
            tradeResult.setShipmentPortId(null);
            tradeResult.setShipmentPort(null);
        } else {
            Optional<WmsDeclarationDocumentsTrade> firstTrade = trades.stream()
                    .filter(trade -> Objects.nonNull(trade.getShipmentPortId()))
                    .findFirst();
            if (firstTrade.isPresent()) {
                tradeResult.setShipmentPortId(firstTrade.get().getShipmentPortId());
                tradeResult.setShipmentPort(firstTrade.get().getShipmentPort());
            } else {
                tradeResult.setShipmentPortId(null);
                tradeResult.setShipmentPort(null);
            }
        }
    }

    private void choiceDestinationCountry(List<WmsDeclarationDocumentsTrade> trades, WmsDeclarationDocumentsTradeResp tradeResult) {
        List<Long> destinationCountryIds = trades.stream().map(WmsDeclarationDocumentsTrade::getDestinationCountryId).filter(ObjectUtil::isNotNull).distinct().toList();
        if (destinationCountryIds.size() != 1) {
            tradeResult.setDestinationCountryId(null);
            tradeResult.setDestinationCountry(null);
        } else {
            Optional<WmsDeclarationDocumentsTrade> firstTrade = trades.stream()
                    .filter(trade -> Objects.nonNull(trade.getDestinationCountryId()))
                    .findFirst();
            if (firstTrade.isPresent()) {
                tradeResult.setDestinationCountryId(firstTrade.get().getDestinationCountryId());
                tradeResult.setDestinationCountry(firstTrade.get().getDestinationCountry());
            } else {
                tradeResult.setDestinationCountryId(null);
                tradeResult.setDestinationCountry(null);
            }
        }
    }

    private void choiceDestinationPort(List<WmsDeclarationDocumentsTrade> trades, WmsDeclarationDocumentsTradeResp tradeResult) {
        List<Long> destinationPortIds = trades.stream().map(WmsDeclarationDocumentsTrade::getDestinationPortId).filter(ObjectUtil::isNotNull).distinct().toList();
        if (destinationPortIds.size() != 1) {
            tradeResult.setDestinationPortId(null);
            tradeResult.setDestinationPort(null);
        } else {
            Optional<WmsDeclarationDocumentsTrade> firstTrade = trades.stream()
                    .filter(trade -> Objects.nonNull(trade.getDestinationPortId()))
                    .findFirst();
            if (firstTrade.isPresent()) {
                tradeResult.setDestinationPortId(firstTrade.get().getDestinationPortId());
                tradeResult.setDestinationPort(firstTrade.get().getDestinationPort());
            } else {
                tradeResult.setDestinationPortId(null);
                tradeResult.setDestinationPort(null);
            }
        }
    }

    public <T> void setIfAllEqualForTrade(Consumer<T> setter,
                                          List<WmsDeclarationDocumentsTrade> trades,
                                          Function<WmsDeclarationDocumentsTrade, T> mapper,
                                          Predicate<T> filter) {
        Set<T> uniqueValues = trades.stream()
                .map(mapper)
                .filter(item -> item != null && filter.test(item))
                .collect(Collectors.toSet());
        if (uniqueValues.size() != 1) {
            setter.accept(null);
        } else {
            setter.accept(uniqueValues.iterator().next());
        }
    }

    public BigDecimal computeSum(List<WmsDeclarationDocumentsTrade> trades,
                                 Function<WmsDeclarationDocumentsTrade, BigDecimal> mapper) {
        return trades.stream()
                .map(mapper)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static <T extends Comparable<T>> void setIfAllEqualForComparable(Consumer<T> setter,
                                                                             List<WmsDeclarationDocumentsTrade> trades,
                                                                             Function<WmsDeclarationDocumentsTrade, T> mapper) {
        // 获取所有映射值
        List<T> values = trades.stream()
                .map(mapper)
                .filter(Objects::nonNull)
                .distinct()  // 去重，确保所有值相同
                .collect(Collectors.toList());

        if (values.size() == 1) {  // 如果有一个非空的唯一值
            setter.accept(values.get(0));
        } else if (values.isEmpty()) {  // 如果没有非空值
            // 检查是否存在至少一个null值
            boolean allNull = trades.stream().allMatch(p -> mapper.apply(p) == null);
            if (allNull) {
                setter.accept(null);
            } else {
                // 存在一个或多个非空值和一个或多个null值，返回非空值
                setter.accept(trades.stream().map(mapper).filter(Objects::nonNull).findFirst().get());
            }
        } else {  // 如果有超过一个不同的非空值
            setter.accept(null);
        }
    }

    public void deleteWithDocumentIds(List<Long> idList) {
        remove(new LambdaQueryWrapper<>(WmsDeclarationDocumentsTrade.class)
                .in(WmsDeclarationDocumentsTrade::getDocumentId, idList));
    }
}
