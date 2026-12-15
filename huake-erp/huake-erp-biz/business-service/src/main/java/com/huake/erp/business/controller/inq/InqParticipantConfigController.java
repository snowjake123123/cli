package com.huake.erp.business.controller.inq;

import com.huake.erp.business.service.inq.InqParticipantConfigService;
import com.huake.erp.business.vo.req.InqParticipantConfigVo;
import com.huake.erp.business.vo.resp.InqParticipantUserVo;
import com.huake.erp.business.vo.resp.InqUserParticipantVo;
import com.huake.erp.model.base.response.BaseResult;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 询价单参与人配置 前端控制器
 *
 * @author 杨海生
 * @since 2026-01-10
 */
@RestController
@RequestMapping("/inqParticipantConfig")
@Api(tags = "询价单参与人配置")
public class InqParticipantConfigController {

    @Resource
    private InqParticipantConfigService inqParticipantConfigService;

    @PostMapping("configParticipants")
    @ApiOperation("配置参与人")
    public BaseResult<Boolean> configParticipants(@RequestBody InqParticipantConfigVo vo) {
        return BaseResult.ofSuccess(inqParticipantConfigService.configParticipants(vo));
    }

    @GetMapping("getByUserId")
    @ApiOperation("根据销售询价人查询参与人")
    public BaseResult<List<InqParticipantUserVo>> getParticipantsByUserId(@RequestParam Long userId) {
        return BaseResult.ofSuccess(inqParticipantConfigService.getParticipantsByUserId(userId));
    }

    @PostMapping("batch/getByUserIds")
    @ApiOperation("根据用户ids批量查询参与人")
    public BaseResult<List<InqUserParticipantVo>> getParticipantsByUserIds(@RequestBody List<Long> userIds) {
        return BaseResult.ofSuccess(inqParticipantConfigService.getParticipantsByUserIds(userIds));
    }


}
