package com.huake.erp.crm.service.es;

import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import org.apache.lucene.search.join.ScoreMode;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.MatchNoneQueryBuilder;
import org.elasticsearch.index.query.QueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 按本次请求的组织参数换算待跟进原因的 ES 索引条件。
 *
 * @author 杨海生
 * @since 2026-11-26
 */
final class CrmFollowupReasonEsQuery {
    private static final String OWNERS = "chargeUsers";
    private static final String PERIOD = OWNERS + ".followupDeadlineFacts.";
    private static final String SCHEDULES = "followupIndexedSchedules";
    private static final long DAY = TimeUnit.DAYS.toMillis(1);

    private final Map<String, Object> settings;
    private final long now;
    private final long today;
    private final Integer advance;

    CrmFollowupReasonEsQuery(CrmCustomerBaseDynamicDataPageSelVo request) {
        settings = request.getParams();
        now = ((Date) settings.get("followupNow")).getTime();
        today = ((Date) settings.get("followupToday")).getTime();
        advance = (Integer) settings.get("scheduleAdvanceDays");
    }

    /**
     * 期限和旧标记与同一可见分管关系匹配，团队有效记录和日程按客户汇总。
     */
    QueryBuilder filter(CrmCustomerBaseDynamicDataPageSelVo request, List<Long> visibleOwnerIds) {
        List<Integer> types = request.getReasonTypes();
        List<Integer> recordTypes = types.stream().filter(type -> type == 3 || type == 4).toList();
        boolean personal = request.getType() == 1;
        BoolQueryBuilder matchingOwner = QueryBuilders.boolQuery().minimumShouldMatch(1);
        if (types.contains(1)) {
            matchingOwner.should(contact());
        }
        if (types.contains(2)) {
            matchingOwner.should(order());
        }
        if (!recordTypes.isEmpty()) {
            matchingOwner.should(QueryBuilders.termsQuery(OWNERS + ".pendingRecordReasonTypes", recordTypes));
        }

        BoolQueryBuilder reasons = QueryBuilders.boolQuery().minimumShouldMatch(1);
        if (matchingOwner.hasClauses()) {
            BoolQueryBuilder owner = QueryBuilders.boolQuery().filter(matchingOwner);
            if (personal) {
                owner.filter(QueryBuilders.termQuery(OWNERS + ".userId", request.getCurrentUserId()));
            } else if (visibleOwnerIds != null) {
                owner.filter(QueryBuilders.termsQuery(OWNERS + ".userId", visibleOwnerIds));
            }
            reasons.should(QueryBuilders.nestedQuery(OWNERS, owner, ScoreMode.None));
        }
        if (!personal && !recordTypes.isEmpty()) {
            reasons.should(QueryBuilders.termsQuery("followupActiveRecordTypes", recordTypes));
        }
        if (types.contains(5) && settings.get("scheduleStartAt") instanceof Date start
                && settings.get("scheduleEndAt") instanceof Date end) {
            BoolQueryBuilder schedule = QueryBuilders.boolQuery().filter(
                    QueryBuilders.rangeQuery(SCHEDULES + ".executeAt").gte(start.getTime()).lt(end.getTime()));
            if (personal) {
                schedule.filter(QueryBuilders.termQuery(SCHEDULES + ".userId", request.getCurrentUserId()));
            }
            reasons.should(QueryBuilders.nestedQuery(SCHEDULES, schedule, ScoreMode.None).ignoreUnmapped(true));
        }
        return reasons.hasClauses() ? reasons : new MatchNoneQueryBuilder();
    }

    /**
     * 普通未跟进期限共用同一起点。保留周期生效后，新增规则仍可凭更早的截止胜出。
     */
    private QueryBuilder contact() {
        Integer newDays = days(0);
        QueryBuilder newWarning = ordinaryWarning("newStartAt", newDays);
        QueryBuilder retained = QueryBuilders.rangeQuery(PERIOD + "retainedContactAt").lte(now);
        BoolQueryBuilder ordinary = QueryBuilders.boolQuery().minimumShouldMatch(1)
                .should(newWarning).should(ordinaryRule("contact", 1)).should(ordinaryRule("contact", 3));
        BoolQueryBuilder frozen = QueryBuilders.boolQuery().filter(retained);
        QueryBuilder frozenWarning = QueryBuilders.rangeQuery(PERIOD + "retainedContactWarningAt").lte(now);
        if (newDays == null) {
            frozen.filter(frozenWarning);
        } else {
            BoolQueryBuilder newWins = QueryBuilders.boolQuery()
                    .filter(QueryBuilders.existsQuery(PERIOD + "newStartAt"))
                    .filter(QueryBuilders.rangeQuery(PERIOD + "retainedContactOffset").gte((newDays + 1L) * DAY));
            frozen.minimumShouldMatch(1)
                    .should(QueryBuilders.boolQuery().filter(newWins).filter(newWarning))
                    .should(QueryBuilders.boolQuery().mustNot(newWins).filter(frozenWarning));
        }
        return QueryBuilders.boolQuery().minimumShouldMatch(1)
                .should(QueryBuilders.boolQuery().mustNot(retained).filter(ordinary)).should(frozen);
    }

    /**
     * 未下单先判断保留周期，再判断当前冻结或普通规则。
     */
    private QueryBuilder order() {
        QueryBuilder retained = QueryBuilders.rangeQuery(PERIOD + "retainedOrderAt").lte(now);
        QueryBuilder frozen = QueryBuilders.termQuery(PERIOD + "frozenOrder", true);
        BoolQueryBuilder current = QueryBuilders.boolQuery().minimumShouldMatch(1)
                .should(QueryBuilders.rangeQuery(PERIOD + "frozenOrderWarningAt").lte(now))
                .should(QueryBuilders.boolQuery().mustNot(frozen).minimumShouldMatch(1)
                        .should(ordinaryRule("order", 2)).should(ordinaryRule("order", 4)));
        return QueryBuilders.boolQuery().minimumShouldMatch(1)
                .should(QueryBuilders.boolQuery().filter(retained)
                        .filter(QueryBuilders.rangeQuery(PERIOD + "retainedOrderWarningAt").lte(now)))
                .should(QueryBuilders.boolQuery().mustNot(retained).filter(current));
    }

    private QueryBuilder ordinaryRule(String field, int rule) {
        return QueryBuilders.boolQuery().filter(QueryBuilders.termQuery(PERIOD + field + "Rule", rule))
                .filter(ordinaryWarning(field + "StartAt", days(rule)));
    }

    private QueryBuilder ordinaryWarning(String field, Integer days) {
        if (days == null || advance == null) {
            return new MatchNoneQueryBuilder();
        }
        return QueryBuilders.rangeQuery(PERIOD + field).lte(today - (days.longValue() - advance) * DAY);
    }

    private Integer days(int rule) {
        return (Integer) settings.get("followupRule" + rule);
    }
}
