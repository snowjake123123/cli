package com.huake.erp.co.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.co.entity.CoConferenceProfile;
import com.huake.erp.co.service.CoConferenceVenueService;
import com.huake.erp.co.vo.req.CoConferenceSettingReqVo;
import com.huake.erp.co.vo.req.CoConferenceVenueUpsertVo;
import com.huake.erp.co.vo.resp.CoConferenceVenueVo;
import com.huake.erp.model.base.constants.ApiUrlConstant;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.user.entity.SysUser;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * 会议地点
 *
 * @author jiangzc
 * @since 2025-02-22
 */
@Api(tags = "会议地点控制层")
@RestController
@RequestMapping(ApiUrlConstant.CO + "common/venue")
public class CoConferenceVenueController {

    @Resource
    private CoConferenceVenueService venueService;

    @ApiOperation("新增会议信息管理")
    @PostMapping("/insert")
    public BaseResult<Integer> insert(@Validated @RequestBody CoConferenceVenueUpsertVo upsertVo) {
        return venueService.insert(upsertVo);
    }

    @ApiOperation("删除会议信息管理")
    @PostMapping("/delete")
    public BaseResult<Integer> delete(@RequestBody List<Long> ids) {
        return venueService.delete(ids);
    }

    @ApiOperation("修改会议信息管理")
    @PostMapping("/edit/{id}")
    public BaseResult<Integer> update(@PathVariable("id") Long id,
                                      @Validated @RequestBody CoConferenceVenueUpsertVo upsertVo) {
        return venueService.edit(id, upsertVo);
    }

    @ApiOperation("修改会议地点状态")
    @PostMapping("/enable/{id}")
    public BaseResult<Integer> updateStatus(@PathVariable("id") Long id,
                                            @RequestParam(value = "enable") Boolean enable) {
        return venueService.updateStatus(id, enable);
    }

    @ApiOperation("会议信息管理列表")
    @PostMapping("/page")
    public BaseResult<Page<CoConferenceVenueVo>> pageList(@RequestBody CoConferenceSettingReqVo reqVo) {
        return venueService.pageList(reqVo);
    }

    @ApiOperation("会议信息管理详情")
    @PostMapping("/detail/{id}")
    public BaseResult<CoConferenceProfile> getById(@PathVariable("id") Long id) {
        return venueService.findById(id);
    }

    @ApiOperation("创建人列表")
    @GetMapping("/creators")
    public BaseResult<List<SysUser>> creators() {
        return venueService.creators();
    }

    @ApiOperation("会议地点是否被引用")
    @PostMapping("/used")
    public BaseResult<Boolean> used(@RequestParam(value = "ids") List<Long> ids) {
        return venueService.used(ids);
    }
}
