package com.huake.erp.hr.service.review;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.co.service.CoConferenceMgtService;
import com.huake.erp.co.vo.req.CoConferenceReqVo;
import com.huake.erp.co.vo.resp.CoConferencePageVo;
import com.huake.erp.hr.dao.PerfReviewMeetingMapper;
import com.huake.erp.hr.entity.review.PerfReviewMeeting;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.LinkedList;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-10-24
 */
@Service
public class PerfReviewMeetingService extends ServiceImpl<PerfReviewMeetingMapper, PerfReviewMeeting> {

    @Resource
    private CoConferenceMgtService conferenceMgtService;

    public List<CoConferencePageVo> listBySchemeId(Long id) {
        List<PerfReviewMeeting> reviewMeetings = list(new LambdaQueryWrapper<PerfReviewMeeting>()
                .eq(PerfReviewMeeting::getReviewId, id));
        List<Long> conferenceIds = reviewMeetings.stream().map(PerfReviewMeeting::getConferenceId).toList();
        if (CollUtil.isNotEmpty(conferenceIds)) {
            CoConferenceReqVo reqVo = new CoConferenceReqVo();
            reqVo.setPageNum(1);
            reqVo.setPageSize(999);
            reqVo.setConferenceIds(conferenceIds);
            reqVo.setTab(1);
            Page<CoConferencePageVo> pageBaseResult = conferenceMgtService.pageList(reqVo);
            return pageBaseResult.getRecords();
        }
        return new LinkedList<>();
    }


}
