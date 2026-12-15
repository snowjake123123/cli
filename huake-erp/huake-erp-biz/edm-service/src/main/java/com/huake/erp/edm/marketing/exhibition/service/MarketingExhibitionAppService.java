package com.huake.erp.edm.marketing.exhibition.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.google.common.collect.Lists;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibition;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionPlan;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionSession;
import com.huake.erp.model.edm.entity.exhibition.MarketingExhibitionVisitRecord;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionAppHomeReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionAppPlanPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionAppVisitPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionPlanPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitDetailReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.req.MarketingExhibitionVisitPageReqVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionAppHomeRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionAppPlanCardRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionPlanPageRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitDetailRespVo;
import com.huake.erp.model.edm.vo.marketing.exhibition.resp.MarketingExhibitionVisitPageRespVo;
import com.huake.erp.security.model.SecurityUserInfo;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 展会营销移动端 Service。
 *
 * @author sunxk
 * @since 2026-07-03
 */
@Service
public class MarketingExhibitionAppService {

    @Resource
    private MarketingExhibitionPlanService planService;

    @Resource
    private MarketingExhibitionVisitService visitService;

    @Resource
    private MarketingExhibitionSessionService sessionService;

    @Resource
    private MarketingExhibitionService exhibitionService;

    public MarketingExhibitionAppHomeRespVo home(MarketingExhibitionAppHomeReqVo reqVo) {
        MarketingExhibitionPlan currentPlan = planService.getVisibleOrDefaultPlan(reqVo.getSelectedPlanId());
        MarketingExhibitionAppHomeRespVo respVo = new MarketingExhibitionAppHomeRespVo();
        if (Objects.nonNull(currentPlan)) {
            respVo.setCurrentPlan(toPlanCard(currentPlan));
            respVo.setTotalVisitCount(Math.toIntExact(countVisit(currentPlan.getId(), null)));
            respVo.setTodayVisitCount(Math.toIntExact(countVisit(currentPlan.getId(), startOfToday())));
        } else {
            respVo.setTotalVisitCount(0);
            respVo.setTodayVisitCount(0);
        }
        return respVo;
    }

    public Page<MarketingExhibitionAppPlanCardRespVo> planPage(MarketingExhibitionAppPlanPageReqVo reqVo) {
        MarketingExhibitionPlanPageReqVo planReqVo = new MarketingExhibitionPlanPageReqVo();
        planReqVo.setPageNum(reqVo.getPageNum());
        planReqVo.setPageSize(reqVo.getPageSize());
        planReqVo.setKeyword(reqVo.getKeyword());
        planReqVo.setDateBegin(reqVo.getStartTimeBegin());
        planReqVo.setDateEnd(reqVo.getStartTimeEnd());
        planReqVo.setIsApp(true);
        // 只查询执行中和已完成的计划
        planReqVo.setPlanStatuses(Lists.newArrayList(BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue()));
        Page<MarketingExhibitionPlanPageRespVo> planPage = planService.pageQuery(planReqVo);
        Page<MarketingExhibitionAppPlanCardRespVo> respPage = new Page<>(planPage.getCurrent(), planPage.getSize(), planPage.getTotal());
        List<MarketingExhibitionAppPlanCardRespVo> cards = planPage.getRecords().stream().map(item -> {
            MarketingExhibitionAppPlanCardRespVo card = BeanUtil.copyProperties(item, MarketingExhibitionAppPlanCardRespVo.class);
            card.setVisitCount(item.getVisitCount());
            return card;
        }).toList();
        fillPlanCardRelationInfo(cards);
        respPage.setRecords(cards);
        return respPage;
    }

    public Page<MarketingExhibitionVisitPageRespVo> visitPage(MarketingExhibitionAppVisitPageReqVo reqVo) {
        MarketingExhibitionPlan currentPlan = planService.getVisibleOrDefaultPlan(reqVo.getSelectedPlanId());
        MarketingExhibitionVisitPageReqVo visitReqVo = new MarketingExhibitionVisitPageReqVo();
        visitReqVo.setPageNum(reqVo.getPageNum());
        visitReqVo.setPageSize(reqVo.getPageSize());
        visitReqVo.setKeyword(reqVo.getKeyword());
        visitReqVo.setPlanId(Objects.nonNull(currentPlan) ? currentPlan.getId() : null);
        return visitService.pageQuery(visitReqVo);
    }

    public MarketingExhibitionVisitDetailRespVo visitDetail(MarketingExhibitionVisitDetailReqVo reqVo) {
        return visitService.detail(reqVo);
    }

    private MarketingExhibitionAppPlanCardRespVo toPlanCard(MarketingExhibitionPlan plan) {
        MarketingExhibitionAppPlanCardRespVo card = BeanUtil.copyProperties(plan, MarketingExhibitionAppPlanCardRespVo.class);
        card.setVisitCount(Math.toIntExact(countVisit(plan.getId(), null)));
        fillPlanCardRelationInfo(Collections.singletonList(card));
        return card;
    }

    /**
     * 批量回填移动端计划卡片的展会、届次和展馆信息，避免分页结果逐条查询。
     *
     * @param cards 移动端计划卡片
     */
    private void fillPlanCardRelationInfo(List<MarketingExhibitionAppPlanCardRespVo> cards) {
        if (Objects.isNull(cards) || cards.isEmpty()) {
            return;
        }
        List<Long> exhibitionIds = cards.stream()
                .map(MarketingExhibitionAppPlanCardRespVo::getExhibitionId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        List<Long> sessionIds = cards.stream()
                .map(MarketingExhibitionAppPlanCardRespVo::getExhibitionSessionId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        // 只查询卡片展示需要的字段，部分字段实体仅用于读取。
        Map<Long, MarketingExhibition> exhibitionMap = exhibitionIds.isEmpty()
                ? Collections.emptyMap()
                : exhibitionService.list(new LambdaQueryWrapper<MarketingExhibition>()
                        .select(MarketingExhibition::getId, MarketingExhibition::getName)
                        .in(MarketingExhibition::getId, exhibitionIds))
                .stream()
                .collect(Collectors.toMap(MarketingExhibition::getId, Function.identity(), (first, second) -> first));
        Map<Long, MarketingExhibitionSession> sessionMap = sessionIds.isEmpty()
                ? Collections.emptyMap()
                : sessionService.list(new LambdaQueryWrapper<MarketingExhibitionSession>()
                        .select(MarketingExhibitionSession::getId,
                                MarketingExhibitionSession::getSessionName,
                                MarketingExhibitionSession::getVenue)
                        .in(MarketingExhibitionSession::getId, sessionIds))
                .stream()
                .collect(Collectors.toMap(MarketingExhibitionSession::getId, Function.identity(), (first, second) -> first));
        cards.forEach(card -> {
            MarketingExhibition exhibition = exhibitionMap.get(card.getExhibitionId());
            if (Objects.nonNull(exhibition)) {
                card.setExhibitionName(exhibition.getName());
            }
            MarketingExhibitionSession session = sessionMap.get(card.getExhibitionSessionId());
            if (Objects.nonNull(session)) {
                card.setSessionName(session.getSessionName());
                card.setVenue(session.getVenue());
            }
        });
    }

    private long countVisit(Long planId, Date beginTime) {
        SecurityUserInfo user = SecurityUtil.getUser();
        return visitService.count(new LambdaQueryWrapper<MarketingExhibitionVisitRecord>()
                .eq(MarketingExhibitionVisitRecord::getTenantId, user.getTenantId())
                .eq(MarketingExhibitionVisitRecord::getOrgId, user.getOrgId())
                .eq(MarketingExhibitionVisitRecord::getPlanId, planId)
                .ge(Objects.nonNull(beginTime), MarketingExhibitionVisitRecord::getVisitTime, beginTime));
    }

    private Date startOfToday() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTime();
    }
}
