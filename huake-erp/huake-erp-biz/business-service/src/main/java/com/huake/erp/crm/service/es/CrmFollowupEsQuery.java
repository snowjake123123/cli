package com.huake.erp.crm.service.es;

import com.huake.erp.crm.enums.CustomerDateTypeEnum;
import com.huake.erp.crm.vo.req.CrmCustomerBaseDynamicDataPageSelVo;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.script.Script;
import org.elasticsearch.search.sort.ScriptSortBuilder;
import org.elasticsearch.search.sort.SortBuilder;
import org.elasticsearch.search.sort.SortBuilders;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.data.elasticsearch.core.query.ScriptField;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 普通私海客户列表的实时释放日期兼容查询。
 *
 * @author 杨海生
 * @since 2026-11-25
 */
final class CrmFollowupEsQuery {

    private static final String CALCULATE = """
            long releaseForCustomer(List facts, Map settings) {
                String personal = (String) settings.personalUser;
                long release = Long.MIN_VALUE;
                Set visible = settings.visibleIds == null ? null : new HashSet(settings.visibleIds);
                for (def fact : facts) {
                    String[] parts = ((String) fact).splitOnToken("|");
                    if (!parts[0].equals("0") || (personal != null && !personal.equals(parts[1]))
                            || (visible != null && !visible.contains(parts[1]))) { continue; }
                    long[] deadlines = new long[2];
                    int[] rules = new int[2];
                    boolean[] retains = new boolean[2];
                    for (int i = 4; i < parts.length; i++) {
                        String[] period = parts[i].splitOnToken(",");
                        if (period.length > 4 && !period[4].equals("_") && Long.parseLong(period[4]) <= settings.now) {
                            int rule = Integer.parseInt(period[0]);
                            retains[rule == 2 || rule == 4 ? 1 : 0] = true;
                        }
                    }
                    for (int i = 4; i < parts.length; i++) {
                        String[] period = parts[i].splitOnToken(",");
                        int rule = Integer.parseInt(period[0]);
                        int index = rule == 2 || rule == 4 ? 1 : 0;
                        boolean retained = period.length > 4 && !period[4].equals("_");
                        if ((retained && Long.parseLong(period[4]) > settings.now)
                                || (!retained && rule != 0 && retains[index])) { continue; }
                        def days = settings.thresholds[rule];
                        long frozenDeadline = Long.parseLong(period[2]);
                        if (frozenDeadline == 0L && days == null) { continue; }
                        long deadline = frozenDeadline != 0L ? frozenDeadline
                                : Long.parseLong(period[1]) + ((long) days + 1L) * 86400000L;
                        if (deadlines[index] == 0L || deadline < deadlines[index]
                                || (deadline == deadlines[index] && rule < rules[index])) {
                            deadlines[index] = deadline;
                            rules[index] = rule;
                        }
                    }
                    long deadline = deadlines[0];
                    if (deadlines[1] != 0L && (deadline == 0L || deadlines[1] < deadline)) {
                        deadline = deadlines[1];
                    }
                    if (deadline == 0L) { return 0L; }
                    if (deadline > release) { release = deadline; }
                }
                return release;
            }
            long release = releaseForCustomer(doc['followupSearchFacts'], params);
            """;
    private static final String FILTER = CALCULATE + """
            return release != Long.MIN_VALUE && (params.releaseFrom == null
                    || (release != 0L && release >= params.releaseFrom && release < params.releaseTo));
            """;
    private static final String SORT = CALCULATE + """
            return release == Long.MIN_VALUE || release == 0L ? (double) params.missingRelease : (double) release;
            """;
    private static final String FIELD = CALCULATE + """
            if (release == Long.MIN_VALUE || release == 0L) { return null; }
            return Long.valueOf(release);
            """;

    private final Map<String, Object> settings = new HashMap<>();
    private final boolean filterRequired;

    CrmFollowupEsQuery(CrmCustomerBaseDynamicDataPageSelVo request, List<Long> visibleIds) {
        Map<String, Object> params = request.getParams();
        List<Object> thresholds = new ArrayList<>(5);
        for (int rule = 0; rule < 5; rule++) {
            thresholds.add(params.get("followupRule" + rule));
        }
        boolean dateFilter = CustomerDateTypeEnum.isRelease(request.getDateType())
                && request.getStartDate() != null && request.getEndDate() != null;
        settings.put("thresholds", thresholds);
        settings.put("now", millis((Date) params.get("followupNow")));
        settings.put("visibleIds", visibleIds == null ? null : visibleIds.stream().map(String::valueOf).toList());
        settings.put("personalUser", Integer.valueOf(1).equals(request.getType()) ? request.getCurrentUserId().toString() : null);
        settings.put("releaseFrom", dateFilter ? millis(request.getStartDate()) : null);
        settings.put("releaseTo", dateFilter ? millis(request.getEndDate()) : null);
        filterRequired = dateFilter;
    }

    void filter(BoolQueryBuilder query) {
        if (filterRequired) {
            query.filter(QueryBuilders.scriptQuery(script(FILTER, settings)));
        }
    }

    SortBuilder<?> releaseSort(SortOrder order) {
        Map<String, Object> sortSettings = new HashMap<>(settings);
        sortSettings.put("missingRelease", order == SortOrder.ASC ? Long.MAX_VALUE : Long.MIN_VALUE);
        return SortBuilders.scriptSort(script(SORT, sortSettings), ScriptSortBuilder.ScriptSortType.NUMBER).order(order);
    }

    ScriptField releaseField() {
        return new ScriptField("liveReleaseAt", script(FIELD, settings));
    }

    private Script script(String source, Map<String, Object> params) {
        return new Script(Script.DEFAULT_SCRIPT_TYPE, Script.DEFAULT_SCRIPT_LANG, source, params);
    }

    private Long millis(Date date) {
        return date == null ? null : date.getTime();
    }
}
